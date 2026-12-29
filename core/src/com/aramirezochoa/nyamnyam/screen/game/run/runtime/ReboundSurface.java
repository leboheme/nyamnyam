package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

/** A surface that can trigger a rebound when crossed from above. */
public interface ReboundSurface extends ActorComponent {
    boolean canReboundFrom();
}
