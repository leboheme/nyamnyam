package com.aramirezochoa.nyamnyam.screen.game.run.creatures;

import com.aramirezochoa.nyamnyam.screen.game.room.CollisionWorld;
import com.aramirezochoa.nyamnyam.screen.game.room.TerrainQueries;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorStateMachine;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.DirectionType;
import com.aramirezochoa.nyamnyam.screen.game.run.ai.VisionQueries;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeActor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeAttackBox;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeAttackComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeExecutionContext;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeIntent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeMotion;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimePlayerComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeVisionDebugComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeWorld;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.Array;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.*;

/** Alternates patrol and observation, keeping a buffer from larger visible actors. */
final class RuntimeTurnerController implements CreatureBrain {

    private final CollisionWorld terrain;
    private final RuntimeWorld world;
    private final RuntimeAttackBox biteBox = RuntimeAttackBox.body();
    private final Array<RuntimeActor> visible = new Array<>(8);
    private RuntimeActor actor;
    private DirectionType facing;
    private DirectionType targetSide;
    private float targetDistance;
    private float senseRemaining;
    private RuntimeActor visibleTarget;
    private RuntimeActor biteTarget;
    private RuntimeAttackComponent attack;
    private float shakeElapsed;
    private final TurnerWatchState watch = new TurnerWatchState();
    private final TurnerRetreatState retreat;

    RuntimeTurnerController(CollisionWorld terrain, RuntimeWorld world, DirectionType facing) {
        this.terrain = terrain;
        retreat = new TurnerRetreatState(terrain, watch);
        this.world = world;
        this.facing = facing;
    }

    @Override public void init(RuntimeActor actor, ActorStateMachine<RuntimeActor, CreatureAction> states) {
        this.actor = actor;
        attack = actor.getComponent(RuntimeAttackComponent.class);
        registerStates(states);
    }

    @Override public void onDisturbed(RuntimeActor actor, ActorStateMachine<RuntimeActor, CreatureAction> states,
                                      RuntimeActor source) {
        if (!canReactToDisturbance(states.currentKey())) return;
        if (states.is(CreatureAction.RETREAT) || states.transitionTo(CreatureAction.RETREAT, actor)) {
            prepareDisturbanceRetreat(source);
        }
    }

    private void registerStates(ActorStateMachine<RuntimeActor, CreatureAction> states) {
        states.register(CreatureAction.PATROL, new MovementState<>(CreatureAction.PATROL, 1,
                TURNER_WALK_MIN_SECONDS, TURNER_WALK_MAX_SECONDS));
        states.register(CreatureAction.OBSERVE, new MovementState<>(CreatureAction.OBSERVE, 0,
                TURNER_PAUSE_MIN_SECONDS, TURNER_PAUSE_MAX_SECONDS));
        states.register(CreatureAction.TURN_PAUSE, new MovementState<>(CreatureAction.TURN_PAUSE, 0,
                TURNER_OBSTACLE_PAUSE_SECONDS, TURNER_OBSTACLE_PAUSE_SECONDS));
        states.register(CreatureAction.FOLLOW, new MovementState<>(CreatureAction.FOLLOW, 1));
        states.register(CreatureAction.WATCH, watch);
        states.register(CreatureAction.RETREAT, retreat);
        states.register(CreatureAction.BITE_WARNING, new MovementState<>(CreatureAction.BITE_WARNING, 0,
                TURNER_BITE_WARNING_SECONDS, TURNER_BITE_WARNING_SECONDS));
        states.register(CreatureAction.BITE_JUMP, new MovementState<>(CreatureAction.BITE_JUMP, 1));
        states.register(CreatureAction.BITE_RECOVERY, new MovementState<>(CreatureAction.BITE_RECOVERY, 0,
                TURNER_BITE_RECOVERY_SECONDS, TURNER_BITE_RECOVERY_SECONDS));
        states.onEnd(CreatureAction.RETREAT, CreatureAction.WATCH);
        states.onEnd(CreatureAction.WATCH, CreatureAction.OBSERVE);
        states.onEnd(CreatureAction.BITE_WARNING, CreatureAction.BITE_JUMP);
        states.onEnd(CreatureAction.BITE_RECOVERY, CreatureAction.OBSERVE);
        states.onEnd(CreatureAction.PATROL, CreatureAction.OBSERVE);
        states.onEnd(CreatureAction.OBSERVE, CreatureAction.PATROL);
        states.onEnd(CreatureAction.TURN_PAUSE, CreatureAction.PATROL);
        states.onExit(CreatureAction.BITE_JUMP, owner -> {
            attack.close();
            biteTarget = null;
            visibleTarget = null;
            targetSide = null;
            senseRemaining = 0;
        });
    }

    @Override public void update(RuntimeActor actor, ActorStateMachine<RuntimeActor, CreatureAction> states,
                                 float deltaTime) {
        RuntimeIntent intent = actor.getIntentComponent().getIntent();
        intent.horizontal = 0;
        if (retreat.isRunningFromDisturbance() || watch.isLookingBack()) {
            states.update(actor, deltaTime);
            facing = intent.facing;
            actor.getComponent(RuntimeVisionDebugComponent.class).setDirection(facing);
            return;
        }
        if (states.is(CreatureAction.BITE_JUMP)) {
            updateBiteJump(states, intent);
            return;
        }
        if (!actor.getMotion().grounded) {
            if (states.is(CreatureAction.BITE_WARNING)) {
                biteTarget = null;
                states.transitionTo(CreatureAction.BITE_RECOVERY, actor);
            }
            return;
        }
        if (states.is(CreatureAction.BITE_RECOVERY)) {
            states.update(actor, deltaTime);
            return;
        }

        Rectangle body = actor.getCollision().bounds;
        RuntimeVisionDebugComponent vision = actor.getComponent(RuntimeVisionDebugComponent.class);
        if ((senseRemaining -= deltaTime) <= 0) {
            senseRemaining = TURNER_SENSE_INTERVAL_SECONDS;
            refreshVisibleTarget(body, vision);
        }

        if (states.is(CreatureAction.BITE_WARNING)) {
            if (visibleTarget != biteTarget || targetSide != facing || targetDistance >= TURNER_RETREAT_TILES
                    || !isGroundMovementBlocked(body, facing.flip(),
                            actor.getComponent(RuntimeCreatureComponent.class).getWalkSpeed() * deltaTime)) {
                biteTarget = null;
                states.transitionTo(CreatureAction.OBSERVE, actor);
                return;
            }
            shakeElapsed += deltaTime;
            states.update(actor, deltaTime);
            if (states.is(CreatureAction.BITE_JUMP)) {
                attack.activate(biteBox, facing, candidate -> candidate == biteTarget, 1,
                        BASIC_ENEMY_DAMAGE_HALVES);
                RuntimeMotion motion = actor.getMotion();
                motion.velocity.y = TURNER_BITE_JUMP_SPEED;
                motion.inertia.y = 0;
                motion.grounded = false;
                updateBiteJump(states, intent);
            }
            return;
        }

        if (targetSide != null) {
            CreatureAction reaction = targetDistance < TURNER_RETREAT_TILES ? CreatureAction.RETREAT
                    : targetDistance > TURNER_FOLLOW_TILES ? CreatureAction.FOLLOW : CreatureAction.WATCH;
            states.transitionTo(reaction, actor);
        } else if (states.is(CreatureAction.FOLLOW) || states.is(CreatureAction.WATCH) || states.is(CreatureAction.RETREAT)) {
            states.transitionTo(CreatureAction.OBSERVE, actor);
        }

        boolean wasPatrolling = states.is(CreatureAction.PATROL);
        states.update(actor, deltaTime);
        if (wasPatrolling && states.is(CreatureAction.OBSERVE)) facing = facing.flip();

        int movement = states.movementSign();
        if (movement != 0) {
            DirectionType heading = targetSide == null ? facing : targetSide;
            DirectionType travel = movement > 0 ? heading : heading.flip();
            float speed = states.is(CreatureAction.FOLLOW) ? TURNER_FOLLOW_SPEED_FACTOR : 1f;
            float step = actor.getComponent(RuntimeCreatureComponent.class).getWalkSpeed() * speed * deltaTime;
            if (isGroundMovementBlocked(body, travel, step)) {
                if (states.is(CreatureAction.PATROL)) {
                    facing = travel.flip();
                    states.transitionTo(CreatureAction.TURN_PAUSE, actor);
                } else if (states.is(CreatureAction.RETREAT)) {
                    facing = targetSide;
                    biteTarget = visibleTarget;
                    shakeElapsed = 0;
                    states.transitionTo(CreatureAction.BITE_WARNING, actor);
                }
            } else {
                intent.horizontal = travel == DirectionType.RIGHT ? speed : -speed;
            }
        }
        intent.facing = targetSide == null ? facing : targetSide;
        vision.setDirection(intent.facing);
    }

    private boolean canReactToDisturbance(CreatureAction action) {
        return switch (action) {
            case PATROL, OBSERVE, TURN_PAUSE, FOLLOW -> true;
            case WATCH, RETREAT -> !retreat.isRunningFromDisturbance() && !watch.isLookingBack();
            default -> false;
        };
    }

    private void prepareDisturbanceRetreat(RuntimeActor source) {
        targetSide = null;
        visibleTarget = null;
        senseRemaining = 0;
        retreat.runFrom(source);
    }

    private boolean isGroundMovementBlocked(Rectangle body, DirectionType direction, float step) {
        return TerrainQueries.hasWallAhead(terrain, body, direction, step)
                || !TerrainQueries.hasGroundAhead(terrain, body, direction, step, 0);
    }

    float shakeOffset() {
        return MathUtils.sin(MathUtils.PI2 * shakeElapsed / TURNER_SHAKE_PERIOD_SECONDS) * TURNER_SHAKE_AMPLITUDE;
    }

    private void updateBiteJump(ActorStateMachine<RuntimeActor, CreatureAction> states, RuntimeIntent intent) {
        RuntimeExecutionContext.currentCombat().resolveAttack(actor, attack);
        if (actor.getMotion().grounded) {
            states.transitionTo(CreatureAction.BITE_RECOVERY, actor);
            return;
        }
        intent.facing = facing;
        intent.horizontal = facing == DirectionType.RIGHT ? TURNER_BITE_TRAVEL_FACTOR : -TURNER_BITE_TRAVEL_FACTOR;
    }

    private void refreshVisibleTarget(Rectangle body, RuntimeVisionDebugComponent vision) {
        float center = body.x + body.width / 2;
        VisionQueries.observe(terrain, world, actor, center, body.y + body.height * vision.getEyeHeightFraction(),
                vision.getDirection(), vision.getField(), visible);
        targetSide = null;
        visibleTarget = null;
        targetDistance = Float.POSITIVE_INFINITY;
        for (RuntimeActor candidate : visible) {
            RuntimeCreatureComponent creature = candidate.getComponent(RuntimeCreatureComponent.class);
            if (candidate.getComponent(RuntimePlayerComponent.class) == null
                    && (creature == null || creature.getSize() == CreatureSize.SMALL)) continue;
            Rectangle other = candidate.getCollision().bounds;
            if (other.y >= body.y + body.height || other.y + other.height <= body.y) continue;
            float offset = other.x + other.width / 2 - center;
            float gap = Math.max(0, Math.abs(offset) - (body.width + other.width) / 2) / terrain.getTileSize();
            if (gap >= targetDistance) continue;
            visibleTarget = candidate;
            targetDistance = gap;
            targetSide = offset >= 0 ? DirectionType.RIGHT : DirectionType.LEFT;
        }
    }
}
