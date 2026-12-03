package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

/** Whether an actor may occupy a position within the current area's boundary. */
public interface RuntimeContainment {
    boolean contains(RuntimeActor actor, float x, float y, float width, float height);
}
