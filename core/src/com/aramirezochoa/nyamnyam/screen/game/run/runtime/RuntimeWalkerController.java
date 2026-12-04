package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.aramirezochoa.nyamnyam.screen.game.core.CollisionWorld;
import com.aramirezochoa.nyamnyam.screen.game.core.TerrainQueries;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.avatar.types.DirectionType;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorBehaviorState;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorController;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorStateMachine;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorStateSignal;
import com.aramirezochoa.nyamnyam.screen.game.run.creature.CreatureAction;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.Array;
import com.aramirezochoa.nyamnyam.screen.game.core.perception.VisionQueries;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.*;

/** Walker decisions composed over shared runtime motion and read-only terrain queries. */
public final class RuntimeWalkerController implements ActorController<RuntimeActor> {
    private final ActorStateMachine<RuntimeActor, CreatureAction> states =
            new ActorStateMachine<RuntimeActor, CreatureAction>();
    private RuntimeActor actor;
    private RuntimeIntent intent;
    private DirectionType facing;
    private final CollisionWorld terrain;
    private final RuntimeWorld world;
    private final RuntimeCombatSystem combat;
    private final Array<RuntimeActor> visible = new Array<RuntimeActor>(8);
    private float senseTimer;
    private float fleeRemaining;

    public RuntimeWalkerController(CollisionWorld terrain, RuntimeWorld world, RuntimeCombatSystem combat,
                                   DirectionType facing) {
        this.terrain = terrain;
        this.world = world;
        this.combat = combat;
        this.facing = facing;
    }

    @Override public void init(RuntimeActor actor) {
        this.actor = actor;
        RuntimeIntentComponent component = actor.getIntentComponent();
        if (component == null) component = actor.addComponent(new RuntimeIntentComponent());
        intent = component.getIntent();
        registerStates();
    }

    @Override public void update(float deltaTime) {
        RuntimeCombatComponent combatState = actor.getComponent(RuntimeCombatComponent.class);
        if (combatState != null && combatState.isStunned()) {
            intent.horizontal = 0;
            return;
        }
        RuntimeVisionDebugComponent vision = actor.getComponent(RuntimeVisionDebugComponent.class);
        if (fleeRemaining <= 0 && !states.is(CreatureAction.FATAL_PROXIMITY)
                && !states.is(CreatureAction.BURST_DELAY)
                && (senseTimer -= deltaTime) <= 0 && vision != null) {
            senseTimer = WALKER_SENSE_INTERVAL_SECONDS;
            Rectangle body = actor.getCollision().bounds;
            VisionQueries.observe(terrain, world, actor, body.x + body.width / 2,
                    body.y + body.height * vision.getEyeHeightFraction(), vision.getDirection(),
                    vision.getField(), visible);
            for (RuntimeActor candidate : visible) {
                if (candidate.getComponent(RuntimePlayerComponent.class) == null) continue;
                Rectangle other = candidate.getCollision().bounds;
                float dx = Math.max(0, Math.max(body.x - other.x - other.width,
                        other.x - body.x - body.width));
                float dy = Math.max(0, Math.max(body.y - other.y - other.height,
                        other.y - body.y - body.height));
                float range = WALKER_REACTION_RANGE_TILES * terrain.getTileSize();
                if (dx * dx + dy * dy >= range * range) continue;
                facing = other.x + other.width / 2 >= body.x + body.width / 2
                        ? DirectionType.LEFT : DirectionType.RIGHT;
                fleeRemaining = MathUtils.random(WALKER_FLEE_MIN_TILES, WALKER_FLEE_MAX_TILES)
                        * terrain.getTileSize();
                states.transitionTo(CreatureAction.FLEE, actor);
                break;
            }
        }
        if (fleeRemaining > 0) {
            float step = actor.getComponent(RuntimeCreatureComponent.class).getType().getWalkSpeed() * deltaTime;
            Rectangle body = actor.getCollision().bounds;
            if (actor.getMotion().grounded && (TerrainQueries.hasWallAhead(terrain, body, facing, step)
                    || !TerrainQueries.hasGroundAhead(terrain, body, facing, step, 0))) {
                fleeRemaining = 0;
                facing = facing.flip();
                senseTimer = 0;
                if (playerWithinBurstRadius()) {
                    states.transitionTo(CreatureAction.FATAL_PROXIMITY, actor);
                } else states.transitionTo(CreatureAction.OBSERVE, actor);
            } else {
                fleeRemaining -= step;
                intent.horizontal = facing == DirectionType.RIGHT ? 1 : -1;
                intent.facing = facing;
                if (vision != null) vision.setDirection(facing);
                if (fleeRemaining <= 0) {
                    facing = facing.flip();
                    states.transitionTo(CreatureAction.OBSERVE, actor);
                }
                return;
            }
        }
        ActorStateSignal signal = states.update(actor, deltaTime);
        if (signal == ActorStateSignal.COMPLETE) chooseNext();
        intent.horizontal = states.movementSign() * (facing == DirectionType.RIGHT ? 1 : -1);
        intent.facing = facing;
        if (vision != null) vision.setDirection(states.is(CreatureAction.RETREAT) ? facing.flip() : facing);
    }

    public CreatureAction getAction() {
        CreatureAction action = states.currentKey();
        return action == null ? CreatureAction.REST : action;
    }

    private void registerStates() {
        states.register(CreatureAction.ADVANCE, new TimedState(CreatureAction.ADVANCE, 1, 0.6f, 1.4f));
        states.register(CreatureAction.OBSERVE, new TimedState(CreatureAction.OBSERVE, 0, 0.8f, 1.8f));
        states.register(CreatureAction.RETREAT, new TimedState(CreatureAction.RETREAT, -1, 0.3f, 0.8f));
        states.register(CreatureAction.REST, new TimedState(CreatureAction.REST, 0, 0.4f, 1.2f));
        states.register(CreatureAction.FLEE, new TimedState(CreatureAction.FLEE, 0, 0, 0));
        states.register(CreatureAction.FATAL_PROXIMITY, new FatalProximityState());
        states.register(CreatureAction.BURST_DELAY, new BurstDelayState());
        states.onEnd(CreatureAction.FATAL_PROXIMITY, CreatureAction.BURST_DELAY);
        states.onEnd(CreatureAction.ADVANCE, CreatureAction.OBSERVE);
        states.onEnd(CreatureAction.RETREAT, CreatureAction.OBSERVE);
        states.onEnd(CreatureAction.OBSERVE, CreatureAction.REST);
        states.onEnd(CreatureAction.REST, CreatureAction.ADVANCE);
        states.start(CreatureAction.OBSERVE, actor);
    }

    private void chooseNext() {
        if (states.is(CreatureAction.OBSERVE)) {
            if (MathUtils.randomBoolean(0.35f)) facing = facing.flip();
            if (MathUtils.randomBoolean(0.3f)) states.restart(CreatureAction.OBSERVE, actor);
        }
    }

    private boolean playerWithinBurstRadius() {
        Rectangle body = actor.getCollision().bounds;
        float x = body.x + body.width / 2, y = body.y + body.height / 2;
        float radius = WALKER_BURST_RADIUS_TILES * terrain.getTileSize();
        for (RuntimeActor candidate : world.getActors()) {
            if (candidate.getComponent(RuntimePlayerComponent.class) != null
                    && candidate.getLifecycle().isActive() && candidate.getCollision().active
                    && RuntimeCombatSystem.reaches(x, y, radius, candidate.getCollision().bounds)) return true;
        }
        return false;
    }

    private final class FatalProximityState implements ActorBehaviorState<RuntimeActor, CreatureAction> {
        private float remaining;
        private float nextObservation;

        @Override public void enter(RuntimeActor actor) {
            remaining = WALKER_FATAL_PROXIMITY_SECONDS;
            nextObservation = 0;
        }
        @Override public ActorStateSignal update(float deltaTime) {
            nextObservation -= deltaTime;
            if (nextObservation <= 0) {
                nextObservation = WALKER_SENSE_INTERVAL_SECONDS;
                RuntimeVisionDebugComponent vision = actor.getComponent(RuntimeVisionDebugComponent.class);
                Rectangle body = actor.getCollision().bounds;
                VisionQueries.observe(terrain, world, actor, body.x + body.width / 2,
                        body.y + body.height * vision.getEyeHeightFraction(), facing,
                        vision.getField(), visible);
            }
            boolean seesPlayer = false;
            for (RuntimeActor candidate : visible) {
                if (candidate.getComponent(RuntimePlayerComponent.class) != null
                        && candidate.getLifecycle().isActive() && candidate.getCollision().active) {
                    seesPlayer = true;
                    break;
                }
            }
            if (!seesPlayer || !playerWithinBurstRadius()) {
                states.transitionTo(CreatureAction.OBSERVE, actor);
                return ActorStateSignal.NONE;
            }
            remaining -= deltaTime;
            return remaining <= 0 ? ActorStateSignal.COMPLETE : ActorStateSignal.NONE;
        }
        @Override public CreatureAction key() { return CreatureAction.FATAL_PROXIMITY; }
        @Override public int movementSign() { return 0; }
    }

    private final class BurstDelayState implements ActorBehaviorState<RuntimeActor, CreatureAction> {
        private float remaining;
        private boolean fired;

        @Override public void enter(RuntimeActor actor) {
            remaining = MathUtils.random(WALKER_BURST_DELAY_MIN_SECONDS,
                    WALKER_BURST_DELAY_MAX_SECONDS);
            fired = false;
        }
        @Override public ActorStateSignal update(float deltaTime) {
            remaining -= deltaTime;
            if (remaining <= 0 && !fired) {
                fired = true;
                combat.burst(world, actor, WALKER_BURST_RADIUS_TILES * terrain.getTileSize());
                actor.getComponent(RuntimeCombatComponent.class).receiveHit(actor);
            }
            return ActorStateSignal.NONE;
        }
        @Override public CreatureAction key() { return CreatureAction.BURST_DELAY; }
        @Override public int movementSign() { return 0; }
        @Override public int priority() { return 100; }
        @Override public boolean canBeInterruptedBy(int priority) { return false; }
    }

    private final class TimedState implements ActorBehaviorState<RuntimeActor, CreatureAction> {
        private final CreatureAction action;
        private final int movementSign;
        private final float minSeconds, maxSeconds;
        private float remaining;
        private RuntimeActor activeActor;

        private TimedState(CreatureAction action, int movementSign, float minSeconds, float maxSeconds) {
            this.action = action;
            this.movementSign = movementSign;
            this.minSeconds = minSeconds;
            this.maxSeconds = maxSeconds;
        }

        @Override public void enter(RuntimeActor actor) {
            activeActor = actor;
            remaining = MathUtils.random(minSeconds, maxSeconds);
        }

        @Override public ActorStateSignal update(float deltaTime) {
            if (!activeActor.getMotion().grounded) return ActorStateSignal.NONE;
            if (movementSign != 0) {
                DirectionType direction = movementSign > 0 ? facing : facing.flip();
                float step = activeActor.getComponent(RuntimeCreatureComponent.class)
                        .getType().getWalkSpeed() * deltaTime;
                if (TerrainQueries.hasWallAhead(terrain, activeActor.getCollision().bounds, direction, step)
                        || !TerrainQueries.hasGroundAhead(terrain, activeActor.getCollision().bounds,
                                direction, step, 0)) {
                    facing = direction.flip();
                    return ActorStateSignal.COMPLETE;
                }
            }
            remaining -= deltaTime;
            return remaining <= 0 ? ActorStateSignal.COMPLETE : ActorStateSignal.NONE;
        }

        @Override public CreatureAction key() { return action; }
        @Override public int movementSign() { return movementSign; }
    }
}
