package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

/** Tracks how much wear an actor can take before capture. */
public final class RuntimeResistanceComponent implements RuntimeComponent {
    private int remaining;

    public RuntimeResistanceComponent(int resistance) {
        remaining = resistance;
    }

    public int getRemaining() { return remaining; }

    boolean wearDown(int amount) {
        int previous = remaining;
        remaining = Math.max(0, remaining - amount);
        return remaining < previous;
    }
}
