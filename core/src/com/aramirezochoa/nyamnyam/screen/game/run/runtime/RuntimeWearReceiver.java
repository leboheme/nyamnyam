package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

/** Actor capability for accepting wear delivered by an attack. */
interface RuntimeWearReceiver extends RuntimeComponent {
    boolean receiveWear(RuntimeActor owner, RuntimeActor source, int amount);
}
