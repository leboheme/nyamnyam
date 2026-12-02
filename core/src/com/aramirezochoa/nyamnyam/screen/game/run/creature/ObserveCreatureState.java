package com.aramirezochoa.nyamnyam.screen.game.run.creature;

import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorBehaviorState;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorStateSignal;

/** Observes one side for a second, turns, then observes the other side. */
final class ObserveCreatureState implements ActorBehaviorState<Creature, CreatureAction> {
    private final float sideSeconds;
    private float remaining;
    private int side;
    private boolean turnRequested;

    ObserveCreatureState(float sideSeconds) {
        this.sideSeconds = sideSeconds;
    }

    @Override public void enter(Creature creature) {
        side = 0;
        remaining = sideSeconds;
        turnRequested = false;
    }

    @Override public ActorStateSignal update(float deltaTime) {
        remaining -= deltaTime;
        if (remaining > 0) return ActorStateSignal.NONE;
        if (side == 0) {
            side = 1;
            remaining = sideSeconds;
            turnRequested = true;
            return ActorStateSignal.NONE;
        }
        turnRequested = false;
        return ActorStateSignal.COMPLETE;
    }

    @Override public CreatureAction key() { return CreatureAction.OBSERVE; }
    @Override public int movementSign() { return 0; }

    @Override public boolean consumeTurnRequest() {
        if (!turnRequested) return false;
        turnRequested = false;
        return true;
    }
}
