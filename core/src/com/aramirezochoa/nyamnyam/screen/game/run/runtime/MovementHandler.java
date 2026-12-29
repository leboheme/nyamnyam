package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

/** Optional control of integration time and reactions to individual physical steps. */
public interface MovementHandler extends ActorComponent {
    /** Returns the portion of this frame available for movement, in seconds. */
    default float limitMovementTime(Actor actor, float deltaTime) { return deltaTime; }

    /** Reports actual displacement after both axes, or up to the first blocking contact. */
    default void onMovementStep(Actor actor, float dx, float dy, float deltaTime) {}

    /** Reports a blocking surface before any remaining axis is integrated. */
    default void onTerrainContact(Actor actor, float normalX, float normalY) {}
}
