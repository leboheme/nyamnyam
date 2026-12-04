package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

/** Capability attached to a runtime actor. */
public interface RuntimeComponent {
    default void update(float deltaTime, RuntimeActor actor) { }
    default void dispose() { }
}
