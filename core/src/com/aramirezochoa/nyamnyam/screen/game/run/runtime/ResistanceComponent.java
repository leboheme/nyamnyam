package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

/** Tracks remaining creature resistance. */
public final class ResistanceComponent implements ActorComponent {
    private float remaining;

    public ResistanceComponent(float resistance) {
        remaining = resistance;
    }

    public float getRemaining() { return remaining; }

    public float wearDown(float amount) {
        if (Float.isFinite(amount) && amount > 0f) remaining = Math.max(0f, remaining - amount);
        return remaining;
    }
}
