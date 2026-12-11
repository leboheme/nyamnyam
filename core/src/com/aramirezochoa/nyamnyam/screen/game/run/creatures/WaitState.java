package com.aramirezochoa.nyamnyam.screen.game.run.creatures;

import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorBehaviorState;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorStateSignal;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Actor;

final class WaitState implements ActorBehaviorState<Actor, CreatureAction> {
    private final CreatureAction key;
    private final float duration;
    private float remaining;

    WaitState(CreatureAction key, float duration) {
        this.key = key;
        this.duration = duration;
    }

    @Override public CreatureAction key() { return key; }
    @Override public void enter(Actor actor) { remaining = duration; }
    @Override public int movementSign() { return 0; }

    @Override
    public ActorStateSignal update(float dt) {
        remaining -= dt;
        return remaining <= 0 ? ActorStateSignal.COMPLETE : ActorStateSignal.NONE;
    }
}
