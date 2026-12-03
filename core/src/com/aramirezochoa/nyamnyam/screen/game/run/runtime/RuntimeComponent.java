package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

/** Capability attached to a runtime actor. */
public interface RuntimeComponent {
    default void init(RuntimeActor actor) { }
    default void update(float deltaTime) { }
    default void dispose() { }
}
