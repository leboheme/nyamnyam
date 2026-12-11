package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

/** Locomotion that can apply a jump impulse from a supporting surface. */
public interface Rebound extends ActorComponent {
    boolean canRebound(Actor actor);
    void rebound(Actor actor);
}
