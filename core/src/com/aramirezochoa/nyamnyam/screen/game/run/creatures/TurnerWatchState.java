package com.aramirezochoa.nyamnyam.screen.game.run.creatures;

import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorBehaviorState;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorStateSignal;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.DirectionType;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeActor;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.TURNER_DISTURBED_LOOK_SECONDS;

/** Watches a visible target or briefly looks back after a disturbance retreat. */
final class TurnerWatchState implements ActorBehaviorState<RuntimeActor, CreatureAction> {
    private RuntimeActor actor;
    private DirectionType lookBack;
    private float remaining;

    void lookBackToward(DirectionType direction) { lookBack = direction; }

    boolean isLookingBack() { return lookBack != null; }

    @Override public void enter(RuntimeActor actor) {
        this.actor = actor;
        remaining = TURNER_DISTURBED_LOOK_SECONDS;
        if (lookBack != null) actor.getIntentComponent().getIntent().facing = lookBack;
    }

    @Override public void exit() {
        actor = null;
        lookBack = null;
    }

    @Override public ActorStateSignal update(float deltaTime) {
        if (lookBack == null || !actor.getMotion().grounded) return ActorStateSignal.NONE;
        remaining -= deltaTime;
        return remaining <= 0 ? ActorStateSignal.COMPLETE : ActorStateSignal.NONE;
    }

    @Override public CreatureAction key() { return CreatureAction.WATCH; }
    @Override public int movementSign() { return 0; }
}
