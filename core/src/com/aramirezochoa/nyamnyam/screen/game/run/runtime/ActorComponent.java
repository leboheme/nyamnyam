package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

/** Capability attached to a runtime actor. */
public interface ActorComponent {
    default void onSpawn(Actor actor) { }
    default void update(float deltaTime, Actor actor) { }
    default void dispose() { }
}
