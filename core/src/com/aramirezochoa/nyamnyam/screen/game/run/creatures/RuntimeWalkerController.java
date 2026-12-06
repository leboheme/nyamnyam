package com.aramirezochoa.nyamnyam.screen.game.run.creatures;

import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorBehaviorState;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorController;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorStateMachine;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorStateSignal;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.DirectionType;
import com.aramirezochoa.nyamnyam.screen.game.run.ai.AiQueries;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeActor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeAttackBox;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeAttackComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeCombatComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeContactHandler;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeExecutionContext;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeIntent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimePlayerComponent;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.Array;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.*;

/** Runs the shared Walker patrol and the species' reaction to an impact. */
public final class RuntimeWalkerController implements ActorController<RuntimeActor> {
    private final CreatureType type;
    private final int tileSize;
    private final Array<? extends TextureRegion> explosionFrames;
    private DirectionType facing;
    private RuntimeActor actor;
    private RuntimeIntent intent;
    private ActorStateMachine<RuntimeActor, CreatureAction> states;
    private RuntimeAttackComponent bite;
    private float targetX;

    RuntimeWalkerController(CreatureType type, int tileSize, DirectionType facing,
                            Array<? extends TextureRegion> explosionFrames) {
        this.type = type;
        this.tileSize = tileSize;
        this.explosionFrames = explosionFrames;
        this.facing = facing;
    }

    @Override public void init(RuntimeActor actor) {
        this.actor = actor;
        intent = actor.getIntentComponent().getIntent();
        if (type == CreatureType.WALKER_B) bite = actor.addComponent(new RuntimeAttackComponent());
        states = CreatureStateMachineFactory.create(actor, CreatureAction.PATROL, null, this::register, this);
        RuntimeCombatComponent combat = actor.getComponent(RuntimeCombatComponent.class);
        combat.setReactions(() -> {
            if (!states.is(CreatureAction.PANIC) && !states.is(CreatureAction.CHARGE)
                    && !reactToImpact(combat.getLastAttacker())) states.restart(CreatureAction.HURT, actor);
        }, () -> states.transitionTo(CreatureAction.DEFEATED, actor));
        if (type == CreatureType.WALKER_X) {
            actor.addComponent(new RuntimeContactHandler() {
                @Override public boolean copyOtherContactBounds(RuntimeActor other, Rectangle before, Rectangle now) {
                    return states.is(CreatureAction.CHARGE) && isPlayer(other)
                            && RuntimeContactHandler.super.copyOtherContactBounds(other, before, now);
                }

                @Override public void onContact(RuntimeActor owner, RuntimeActor other, boolean otherRebounded) {
                    if (states.is(CreatureAction.CHARGE) && owner.getMotion().grounded && isPlayer(other)) {
                        states.transitionTo(CreatureAction.BURST_DELAY, owner);
                    }
                }
            });
        }
    }

    private void register(ActorStateMachine<RuntimeActor, CreatureAction> machine) {
        machine.register(CreatureAction.PATROL, new Patrol());
        if (type == CreatureType.WALKER) {
            machine.register(CreatureAction.PANIC, new Panic());
            machine.onEnd(CreatureAction.PANIC, CreatureAction.PATROL);
        } else {
            machine.register(CreatureAction.CHARGE, new Charge());
            machine.onEnd(CreatureAction.CHARGE, CreatureAction.PATROL);
        }
        if (type == CreatureType.WALKER_X) {
            machine.register(CreatureAction.BURST_DELAY, new WalkerBurstDelayState(tileSize, explosionFrames));
        }
    }

    public boolean reactToImpact(RuntimeActor source) {
        if (source == null || !states.is(CreatureAction.PATROL)) return false;
        targetX = centerX(source);
        float offset = targetX - centerX(actor);
        if (offset != 0) facing = offset < 0 ? DirectionType.LEFT : DirectionType.RIGHT;
        if (type == CreatureType.WALKER) {
            facing = facing.flip();
            return states.transitionTo(CreatureAction.PANIC, actor);
        }
        return states.transitionTo(CreatureAction.CHARGE, actor);
    }

    public void resetAfterCapture() {
        if (bite != null) bite.close();
        states.start(CreatureAction.PATROL, actor);
    }

    @Override public void update(float deltaTime) {
        states.update(actor, deltaTime);
        intent.facing = facing;
    }

    CreatureAction getAction() { return states.currentKey(); }
    DirectionType getFacing() { return facing; }

    private static boolean isPlayer(RuntimeActor target) {
        return target.getComponent(RuntimePlayerComponent.class) != null;
    }

    private static float centerX(RuntimeActor target) {
        Rectangle body = target.getCollision().bounds;
        return body.x + body.width / 2;
    }

    private float speed() { return actor.getComponent(RuntimeCreatureComponent.class).getWalkSpeed(); }

    private float sign() { return facing == DirectionType.RIGHT ? 1f : -1f; }

    private boolean blocked(AiQueries.Context ai, float step, boolean avoidEdges) {
        return ai.hasWallAhead(facing, step)
                || (avoidEdges && actor.getMotion().grounded && !ai.hasGroundAhead(facing, step));
    }

    private abstract class WalkerState implements ActorBehaviorState<RuntimeActor, CreatureAction> {
        @Override public int movementSign() { return (int) Math.signum(intent.horizontal); }
    }

    /** Walks in short bursts with a stationary look between them. */
    private final class Patrol extends WalkerState {
        private float remaining;
        private boolean looking;

        @Override public CreatureAction key() { return CreatureAction.PATROL; }

        @Override public void enter(RuntimeActor owner) {
            looking = false;
            remaining = MathUtils.random(WALKER_MOVE_MIN_SECONDS, WALKER_MOVE_MAX_SECONDS);
        }

        @Override public ActorStateSignal update(float dt) {
            if (!actor.getMotion().grounded) return ActorStateSignal.NONE;
            remaining -= dt;
            if (looking) {
                if (remaining > 0) return ActorStateSignal.NONE;
                enter(actor);
            }
            if (remaining <= 0 || blocked(AiQueries.createContext(actor), speed() * dt, true)) {
                facing = facing.flip();
                looking = true;
                remaining = WALKER_OBSERVE_SIDE_SECONDS;
                return ActorStateSignal.NONE;
            }
            intent.horizontal = sign();
            return ActorStateSignal.NONE;
        }
    }

    /** Runs away for a fixed time, turning at walls and running off edges. */
    private final class Panic extends WalkerState {
        private float remaining;

        @Override public CreatureAction key() { return CreatureAction.PANIC; }
        @Override public void enter(RuntimeActor owner) { remaining = WALKER_PANIC_SECONDS; }

        @Override public ActorStateSignal update(float dt) {
            remaining -= dt;
            if (remaining <= 0) return ActorStateSignal.COMPLETE;
            AiQueries.Context ai = AiQueries.createContext(actor);
            float step = speed() * WALKER_RUN_SPEED_FACTOR * dt;
            if (blocked(ai, step, false)) facing = facing.flip();
            if (!blocked(ai, step, false)) intent.horizontal = sign() * WALKER_RUN_SPEED_FACTOR;
            return ActorStateSignal.NONE;
        }
    }

    /** Charges toward the attacker's X until arrival, a wall or loss of footing. */
    private final class Charge extends WalkerState {
        @Override public CreatureAction key() { return CreatureAction.CHARGE; }

        @Override public void enter(RuntimeActor owner) {
            if (bite != null) bite.activate(RuntimeAttackBox.body(), facing, RuntimeWalkerController::isPlayer,
                    1, BASIC_ENEMY_DAMAGE_HALVES);
        }

        @Override public void exit() {
            if (bite != null) bite.close();
        }

        @Override public ActorStateSignal update(float dt) {
            if (!actor.getMotion().grounded) return ActorStateSignal.COMPLETE;
            if (bite != null) RuntimeExecutionContext.currentCombat().resolveAttack(actor, bite);
            float distance = (targetX - centerX(actor)) * sign();
            float normalStep = speed() * dt;
            if (distance <= 0.01f || normalStep <= 0) return ActorStateSignal.COMPLETE;
            float step = Math.min(distance, normalStep * WALKER_RUN_SPEED_FACTOR);
            if (AiQueries.createContext(actor).hasWallAhead(facing, step)) return ActorStateSignal.COMPLETE;
            intent.horizontal = sign() * step / normalStep;
            return ActorStateSignal.NONE;
        }
    }
}
