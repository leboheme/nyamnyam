package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

/** Tracks maximum resistance, the current cycle's starting value and remaining resistance. */
public final class RuntimeResistanceComponent implements RuntimeComponent {
    private final int maximum;
    private int cycleResistance;
    private int remaining;

    public RuntimeResistanceComponent(int resistance) {
        maximum = cycleResistance = remaining = resistance;
    }

    public int getRemaining() { return remaining; }

    public int wearDown(int amount) {
        if (amount > 0) remaining = Math.max(0, remaining - amount);
        return remaining;
    }

    void restoreFull() {
        cycleResistance = remaining = maximum;
    }

    void halveCycle() {
        cycleResistance = remaining = Math.max(1, cycleResistance / 2);
    }
}
