package com.aramirezochoa.nyamnyam.screen.game.run.creatures;

import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorController;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorStateMachine;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.DirectionType;
import com.aramirezochoa.nyamnyam.screen.game.run.ai.AiQueries;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeActor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeContactHandler;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeIntent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimePlayerComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeVisionDebugComponent;
import com.badlogic.gdx.math.Rectangle;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.*;

/** Coordinates Walker's patrol, flight and contact-triggered burst. */
public final class RuntimeWalkerController implements ActorController<RuntimeActor> {
    private final WalkerObserveState observe = new WalkerObserveState(this::flipFacing);
    private final WalkerScareJumpState scare = new WalkerScareJumpState(observe, direction -> facing = direction);
    private final int tileSize;
    private ActorStateMachine<RuntimeActor, CreatureAction> states;
    private RuntimeActor actor;
    private RuntimeIntent intent;
    private DirectionType facing;
    private AiQueries.Observation lastSeen;
    private boolean seesPlayer;
    private boolean lastSeenOnAnotherSpan;
    private float senseTimer;
    private float unseenSeconds;
    private float blockedSeconds;

    public RuntimeWalkerController(int tileSize, DirectionType facing) {
        this.tileSize = tileSize;
        this.facing = facing;
    }

    @Override public void init(RuntimeActor actor) {
        this.actor = actor;
        intent = actor.getIntentComponent().getIntent();
        states = CreatureStateMachineFactory.create(actor, CreatureAction.PATROL, null,
                this::registerStates, this);
        CreatureStateMachineFactory.onDisturbed(actor, states, CreatureAction.SCARE_JUMP,
                action -> action == CreatureAction.PATROL || action == CreatureAction.OBSERVE && !observe.isAfterScare(),
                scare::faceSource);
        actor.addComponent(new RuntimeContactHandler() {
            @Override public boolean copyOtherContactBounds(RuntimeActor other, Rectangle before, Rectangle now) {
                return isAngry() && other.getComponent(RuntimePlayerComponent.class) != null
                        && RuntimeContactHandler.super.copyOtherContactBounds(other, before, now);
            }

            @Override public void onContact(RuntimeActor owner, RuntimeActor other, boolean otherRebounded) {
                if (isAngry() && other.getComponent(RuntimePlayerComponent.class) != null) {
                    states.transitionTo(CreatureAction.BURST_DELAY, owner);
                }
            }
        });
    }

    @Override public void update(float deltaTime) {
        AiQueries.Context ai = AiQueries.createContext(actor);
        RuntimeVisionDebugComponent vision = actor.getComponent(RuntimeVisionDebugComponent.class);
        float step = actor.getComponent(RuntimeCreatureComponent.class).getWalkSpeed() * deltaTime;
        switch (states.currentKey()) {
            case PATROL -> updatePatrol(ai, vision, step, deltaTime);
            case FLEE -> updateFlee(ai, vision, step, deltaTime);
            case PURSUE, BLOCKED_PURSUIT -> updatePursuit(ai, vision, step, deltaTime);
            default -> states.update(actor, deltaTime);
        }

        intent.horizontal = states.movementSign() * (facing == DirectionType.RIGHT ? 1 : -1);
        intent.facing = facing;
        vision.setDirection(states.is(CreatureAction.FLEE) ? facing.flip() : facing);
    }

    private void updatePatrol(AiQueries.Context ai, RuntimeVisionDebugComponent vision, float step, float dt) {
        observePlayer(ai, vision, facing, dt);
        if (seesPlayer && lastSeen.distanceTo(actor.getCollision().bounds) < WALKER_VISION_RANGE_TILES * tileSize) {
            facing = directionToLastSeen().flip();
            states.transitionTo(CreatureAction.FLEE, actor);
            updateFlee(ai, vision, step, 0);
        } else if (isBlocked(ai, facing, step)) {
            flipFacing();
            if (isBlocked(ai, facing, step)) states.transitionTo(CreatureAction.OBSERVE, actor);
        }
    }

    private void updateFlee(AiQueries.Context ai, RuntimeVisionDebugComponent vision, float step, float dt) {
        observePlayer(ai, vision, facing.flip(), dt);
        if (!seesPlayer) {
            states.transitionTo(CreatureAction.PATROL, actor);
            return;
        }

        facing = directionToLastSeen().flip();
        if (!isBlocked(ai, facing, step)) return;

        if (lastSeen.distanceTo(actor.getCollision().bounds) < WALKER_CORNERED_RANGE_TILES * tileSize) {
            flipFacing();
            lastSeenOnAnotherSpan = lastSeen.grounded() && !ai.isOnSameWalkingSpan(lastSeen);
            blockedSeconds = 0;
            states.transitionTo(CreatureAction.PURSUE, actor);
            updatePursuit(ai, vision, step, 0);
        } else {
            flipFacing();
            states.transitionTo(CreatureAction.OBSERVE, actor);
        }
    }

    private void updatePursuit(AiQueries.Context ai, RuntimeVisionDebugComponent vision, float step, float dt) {
        observePlayer(ai, vision, facing, dt);
        if (!seesPlayer && lastSeenOnAnotherSpan) {
            states.transitionTo(CreatureAction.PERPLEXED, actor);
            return;
        }
        if (unseenSeconds >= WALKER_SEARCH_SECONDS) {
            states.transitionTo(CreatureAction.PATROL, actor);
            return;
        }

        facing = directionToLastSeen();
        boolean reachedLastSeen = (!seesPlayer || lastSeenOnAnotherSpan) && distanceToLastSeenX() <= step;
        boolean blocked = reachedLastSeen || isBlocked(ai, facing, step);
        if (blocked) {
            states.transitionTo(CreatureAction.BLOCKED_PURSUIT, actor);
            if (seesPlayer && (blockedSeconds += dt) >= WALKER_BLOCKED_SECONDS) {
                states.transitionTo(CreatureAction.OBSERVE, actor);
            }
        } else {
            blockedSeconds = 0;
            states.transitionTo(CreatureAction.PURSUE, actor);
        }
    }

    private void observePlayer(AiQueries.Context ai, RuntimeVisionDebugComponent vision,
                               DirectionType direction, float dt) {
        if ((senseTimer -= dt) <= 0) {
            senseTimer = WALKER_SENSE_INTERVAL_SECONDS;
            AiQueries.Observation observed = ai.observePlayer(direction, vision.getField(), vision.getEyeHeightFraction());
            seesPlayer = observed != null;
            if (seesPlayer) {
                lastSeen = observed;
                if (isAngry() && observed.grounded() && actor.getMotion().grounded) {
                    lastSeenOnAnotherSpan = !ai.isOnSameWalkingSpan(observed);
                }
            }
        }
        unseenSeconds = seesPlayer ? 0 : unseenSeconds + dt;
    }

    private boolean isBlocked(AiQueries.Context ai, DirectionType direction, float step) {
        return actor.getMotion().grounded
                && (ai.hasWallAhead(direction, step) || !ai.hasGroundAhead(direction, step));
    }

    private DirectionType directionToLastSeen() {
        Rectangle body = actor.getCollision().bounds;
        float offset = lastSeen.centerX() - (body.x + body.width / 2);
        if (offset == 0) return facing;
        return offset > 0 ? DirectionType.RIGHT : DirectionType.LEFT;
    }

    private float distanceToLastSeenX() {
        Rectangle body = actor.getCollision().bounds;
        return Math.abs(lastSeen.centerX() - (body.x + body.width / 2));
    }

    private void flipFacing() { facing = facing.flip(); }

    public CreatureAction getAction() { return states.currentKey(); }

    boolean isAngry() {
        return states.is(CreatureAction.PURSUE) || states.is(CreatureAction.BLOCKED_PURSUIT);
    }

    private void registerStates(ActorStateMachine<RuntimeActor, CreatureAction> states) {
        states.register(CreatureAction.PATROL, new MovementState<>(CreatureAction.PATROL, 1));
        states.register(CreatureAction.OBSERVE, observe);
        states.register(CreatureAction.FLEE, new MovementState<>(CreatureAction.FLEE, 1));
        states.register(CreatureAction.PURSUE, new MovementState<>(CreatureAction.PURSUE, 1));
        states.register(CreatureAction.BLOCKED_PURSUIT, new MovementState<>(CreatureAction.BLOCKED_PURSUIT, 0));
        states.register(CreatureAction.PERPLEXED,
                new MovementState<>(CreatureAction.PERPLEXED, 0, WALKER_PERPLEXED_SECONDS, WALKER_PERPLEXED_SECONDS));
        states.register(CreatureAction.BURST_DELAY, new WalkerBurstDelayState(tileSize));
        states.register(CreatureAction.SCARE_JUMP, scare);
        states.onEnd(CreatureAction.SCARE_JUMP, CreatureAction.OBSERVE);
        states.onEnd(CreatureAction.OBSERVE, CreatureAction.PATROL);
        states.onEnd(CreatureAction.PERPLEXED, CreatureAction.PATROL);
        for (CreatureAction action : new CreatureAction[]{CreatureAction.OBSERVE, CreatureAction.PERPLEXED}) {
            states.onExit(action, owner -> {
                senseTimer = 0;
                seesPlayer = false;
            });
        }
    }
}
