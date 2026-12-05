package com.aramirezochoa.nyamnyam.screen.game.run.creatures;

import com.aramirezochoa.nyamnyam.screen.game.room.CollisionWorld;
import com.aramirezochoa.nyamnyam.screen.game.room.TerrainQueries;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorController;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorStateMachine;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorStateSignal;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.DirectionType;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.VisionQueries;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeActor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeCombatSystem;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeIntent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeIntentComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimePlayerComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeVisionDebugComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeWorld;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.Array;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.*;

/** Walker decisions composed over shared runtime motion and read-only terrain queries. */
public final class RuntimeWalkerController implements ActorController<RuntimeActor> {
    private ActorStateMachine<RuntimeActor, CreatureAction> states;
    private RuntimeActor actor;
    private RuntimeIntent intent;
    private DirectionType facing;
    private final CollisionWorld terrain;
    private final RuntimeWorld world;
    private final Array<RuntimeActor> visible = new Array<RuntimeActor>(8);
    private float senseTimer;
    private float fleeRemaining;
    private final WalkerObserveState observe = new WalkerObserveState(this::flipFacing);
    private final WalkerScareJumpState scare = new WalkerScareJumpState(observe, direction -> facing = direction);

    public RuntimeWalkerController(CollisionWorld terrain, RuntimeWorld world, DirectionType facing) {
        this.terrain = terrain;
        this.world = world;
        this.facing = facing;
    }

    @Override public void init(RuntimeActor actor) {
        this.actor = actor;
        RuntimeIntentComponent component = actor.getIntentComponent();
        if (component == null) component = actor.addComponent(new RuntimeIntentComponent());
        intent = component.getIntent();
        states = CreatureStateMachineFactory.create(actor, CreatureAction.OBSERVE, null,
                this::registerStates, this);
        CreatureStateMachineFactory.onDisturbed(actor, states, CreatureAction.SCARE_JUMP,
                action -> switch (action) {
                    case ADVANCE, REST, RETREAT -> true;
                    case OBSERVE -> !observe.isAfterScare();
                    default -> false;
                }, scare::faceSource);
    }

    @Override public void update(float deltaTime) {
        RuntimeVisionDebugComponent vision = actor.getComponent(RuntimeVisionDebugComponent.class);
        if (!observe.isAfterScare() && !states.is(CreatureAction.SCARE_JUMP) && fleeRemaining <= 0 && !states.is(CreatureAction.FATAL_PROXIMITY)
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
        if (patrolDirectionBlocked(deltaTime)) {
            states.transitionTo(CreatureAction.OBSERVE, actor);
        } else if (states.update(actor, deltaTime) == ActorStateSignal.COMPLETE) {
            chooseNext();
        }
        intent.horizontal = states.movementSign() * (facing == DirectionType.RIGHT ? 1 : -1);
        intent.facing = facing;
        if (vision != null) vision.setDirection(states.is(CreatureAction.RETREAT) ? facing.flip() : facing);
    }

    private void flipFacing() { facing = facing.flip(); }

    public CreatureAction getAction() {
        CreatureAction action = states.currentKey();
        return action == null ? CreatureAction.REST : action;
    }

    private void registerStates(ActorStateMachine<RuntimeActor, CreatureAction> states) {
        states.register(CreatureAction.ADVANCE, new MovementState<>(CreatureAction.ADVANCE, 1, 0.6f, 1.4f));
        states.register(CreatureAction.OBSERVE, observe);
        states.register(CreatureAction.RETREAT, new MovementState<>(CreatureAction.RETREAT, -1, 0.3f, 0.8f));
        states.register(CreatureAction.REST, new MovementState<>(CreatureAction.REST, 0, 0.4f, 1.2f));
        states.register(CreatureAction.FLEE, new MovementState<>(CreatureAction.FLEE, 0));
        states.register(CreatureAction.FATAL_PROXIMITY, new WalkerFatalProximityState(
                terrain, world, () -> facing, visible, this::playerWithinBurstRadius,
                () -> states.transitionTo(CreatureAction.OBSERVE, actor)));
        states.register(CreatureAction.BURST_DELAY, new WalkerBurstDelayState(terrain.getTileSize()));
        states.register(CreatureAction.SCARE_JUMP, scare);
        states.onEnd(CreatureAction.SCARE_JUMP, CreatureAction.OBSERVE);
        states.onEnd(CreatureAction.FATAL_PROXIMITY, CreatureAction.BURST_DELAY);
        states.onEnd(CreatureAction.ADVANCE, CreatureAction.OBSERVE);
        states.onEnd(CreatureAction.RETREAT, CreatureAction.OBSERVE);
        states.onEnd(CreatureAction.OBSERVE, CreatureAction.REST);
        states.onEnd(CreatureAction.REST, CreatureAction.ADVANCE);
        states.onExit(CreatureAction.FLEE, owner -> fleeRemaining = 0);
    }

    private boolean patrolDirectionBlocked(float deltaTime) {
        int movement = states.movementSign();
        if (movement == 0 || !actor.getMotion().grounded) return false;
        DirectionType direction = movement > 0 ? facing : facing.flip();
        Rectangle body = actor.getCollision().bounds;
        float step = actor.getComponent(RuntimeCreatureComponent.class).getType().getWalkSpeed() * deltaTime;
        if (!TerrainQueries.hasWallAhead(terrain, body, direction, step)
                && TerrainQueries.hasGroundAhead(terrain, body, direction, step, 0)) return false;
        facing = direction.flip();
        return true;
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
}
