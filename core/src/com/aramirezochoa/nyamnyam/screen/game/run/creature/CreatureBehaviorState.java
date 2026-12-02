package com.aramirezochoa.nyamnyam.screen.game.run.creature;

/** One reusable action in a creature behavior FSM. */
interface CreatureBehaviorState {
    void enter(Creature creature);
    default void exit() { }
    CreatureStateSignal update(float deltaTime);
    CreatureAction action();
    int movementSign();
    default int priority() { return 0; }
    default boolean canBeInterruptedBy(int incomingPriority) { return true; }
    default boolean consumeTurnRequest() { return false; }
}
