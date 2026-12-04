package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

/** Locomotion that can apply a jump impulse from a supporting surface. */
public interface RuntimeRebound extends RuntimeComponent {
    boolean canRebound(RuntimeActor actor);
    void rebound(RuntimeActor actor);
}
