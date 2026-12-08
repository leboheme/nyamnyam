package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

/** Whether an actor may occupy a position within the current area's boundary. */
public interface RuntimeContainment {
    boolean contains(RuntimeActor actor, float x, float y, float width, float height);

    /** Whether this candidate may overlap a blocking cell in the world collision grid. */
    default boolean allowsBlockingCellOverlap(RuntimeActor actor, float x, float y, float width, float height,
                                              int column, int row) {
        return false;
    }
}
