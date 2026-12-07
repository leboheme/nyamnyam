package com.aramirezochoa.nyamnyam.screen.game.run.creatures;

import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorBehaviorState;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorStateSignal;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeActor;

/** A stationary reaction which preserves the actor's physical inertia. */
final class CreatureReactionState implements ActorBehaviorState<RuntimeActor, CreatureAction> {
    static final int HURT_PRIORITY = 1000;

    private final CreatureAction action;
    private final float duration;
    private float remaining;

    CreatureReactionState(CreatureAction action, float duration) {
        this.action = action;
        this.duration = duration;
    }

    @Override public void enter(RuntimeActor actor) {
        actor.getIntentComponent().getIntent().horizontal = 0;
        remaining = duration;
    }

    void setRemaining(float seconds) { remaining = seconds; }

    @Override public ActorStateSignal update(float deltaTime) {
        if (action == CreatureAction.DEFEATED || action == CreatureAction.CAPTURED) return ActorStateSignal.NONE;
        remaining -= deltaTime;
        return remaining <= 0 ? ActorStateSignal.COMPLETE : ActorStateSignal.NONE;
    }

    @Override public CreatureAction key() { return action; }
    @Override public int movementSign() { return 0; }
    @Override public int priority() { return action == CreatureAction.DEFEATED ? Integer.MAX_VALUE : HURT_PRIORITY; }
    @Override public boolean canBeInterruptedBy(int priority) { return action != CreatureAction.DEFEATED; }
}
