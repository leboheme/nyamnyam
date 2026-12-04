package com.aramirezochoa.nyamnyam.screen.game.run.actor;



/** Reusable state for an actor controller. */
public interface ActorBehaviorState<C, S> {
    void enter(C context);
    default void exit() { }
    ActorStateSignal update(float deltaTime);
    S key();
    int movementSign();
    default int priority() { return 0; }
    default boolean canBeInterruptedBy(int incomingPriority) { return true; }
    default DirectionType facingOverride(C context) { return null; }
    default boolean consumeTurnRequest() { return false; }
}
