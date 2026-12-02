package com.aramirezochoa.nyamnyam.screen.game.run.creature;

/** State used by the brain for an externally-timed action or reaction. */
final class StaticCreatureState implements CreatureBehaviorState {
    private final CreatureAction action;
    private final int priority;
    private final boolean interruptible;

    StaticCreatureState(CreatureAction action) { this(action, 0, true); }
    StaticCreatureState(CreatureAction action, int priority, boolean interruptible) {
        this.action = action;
        this.priority = priority;
        this.interruptible = interruptible;
    }

    @Override public void enter(Creature creature) { }
    @Override public void exit() { }
    @Override public CreatureStateSignal update(float deltaTime) { return CreatureStateSignal.NONE; }
    @Override public CreatureAction action() { return action; }
    @Override public int movementSign() { return 0; }
    @Override public int priority() { return priority; }
    @Override public boolean canBeInterruptedBy(int incomingPriority) {
        return interruptible || incomingPriority > priority;
    }
}
