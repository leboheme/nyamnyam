package com.aramirezochoa.nyamnyam.screen.game.run.creature;

/** Lifecycle callback invoked whenever a creature state is left. */
interface CreatureStateExitListener {
    void onExit(Creature creature);
}
