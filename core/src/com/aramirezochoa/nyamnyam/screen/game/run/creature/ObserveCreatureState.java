package com.aramirezochoa.nyamnyam.screen.game.run.creature;

/** Observes one side for a second, turns, then observes the other side. */
final class ObserveCreatureState implements CreatureBehaviorState {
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

    @Override public CreatureStateSignal update(float deltaTime) {
        remaining -= deltaTime;
        if (remaining > 0) return CreatureStateSignal.NONE;
        if (side == 0) {
            side = 1;
            remaining = sideSeconds;
            turnRequested = true;
            return CreatureStateSignal.NONE;
        }
        turnRequested = false;
        return CreatureStateSignal.COMPLETE;
    }

    @Override public CreatureAction action() { return CreatureAction.OBSERVE; }
    @Override public int movementSign() { return 0; }

    @Override public boolean consumeTurnRequest() {
        if (!turnRequested) return false;
        turnRequested = false;
        return true;
    }
}
