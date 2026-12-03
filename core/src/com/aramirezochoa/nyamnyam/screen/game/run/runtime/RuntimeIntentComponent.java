package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

/** Intent component shared by player, creature and other controllable actors. */
public final class RuntimeIntentComponent implements RuntimeComponent {
    private final RuntimeIntent intent = new RuntimeIntent();

    public RuntimeIntent getIntent() { return intent; }

}
