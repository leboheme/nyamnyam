package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

/** Tracks original and remaining resistance. */
public final class RuntimeResistanceComponent implements RuntimeComponent {
    private int remaining;

    public RuntimeResistanceComponent(int resistance) {
        remaining = resistance;
    }

    public int getRemaining() { return remaining; }

    public int wearDown(int amount) {
        if (amount > 0) remaining = Math.max(0, remaining - amount);
        return remaining;
    }
}
