package com.aramirezochoa.nyamnyam.screen.game.run.creatures;

import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorBehaviorState;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorStateSignal;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeActor;

/** Releases a one-way platform and waits for the actor to land. */
final class DropState implements ActorBehaviorState<RuntimeActor, CreatureAction> {
    private RuntimeActor actor;
    private boolean started;

    @Override public CreatureAction key() { return CreatureAction.DROP; }

    @Override public void enter(RuntimeActor actor) {
        this.actor = actor;
        actor.getIntentComponent().getIntent().horizontal = 0;
        started = actor.tryDropThroughPlatform();
    }

    @Override public ActorStateSignal update(float deltaTime) {
        return !started || actor.getMotion().grounded ? ActorStateSignal.COMPLETE : ActorStateSignal.NONE;
    }

    @Override public void exit() { actor = null; }
    @Override public int movementSign() { return 0; }
}
