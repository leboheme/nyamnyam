package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

/** Intent component shared by player, creature and other controllable actors. */
public final class IntentComponent implements ActorComponent {
    private final Intent intent = new Intent();

    public Intent getIntent() { return intent; }

}
