package com.aramirezochoa.nyamnyam.screen.game.run.actor;

/** Callback invoked when an actor state is left. */
public interface ActorStateExitListener<C> {
    void onExit(C context);
}
