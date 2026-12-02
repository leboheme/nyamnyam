package com.aramirezochoa.nyamnyam.screen.game.run.creature;

import com.aramirezochoa.nyamnyam.screen.game.core.entity.avatar.types.DirectionType;

/** One reusable action in a creature behavior FSM. */
interface CreatureBehaviorState {
    void enter(Creature creature);
    default void exit() { }
    CreatureStateSignal update(float deltaTime);
    CreatureAction action();
    int movementSign();
    default int priority() { return 0; }
    default boolean canBeInterruptedBy(int incomingPriority) { return true; }
    default DirectionType facingOverride(Creature creature) { return null; }
    default boolean consumeTurnRequest() { return false; }
}
