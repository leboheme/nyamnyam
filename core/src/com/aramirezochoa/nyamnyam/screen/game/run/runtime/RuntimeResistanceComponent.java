package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

/** Tracks how much wear an actor can take before capture. */
public final class RuntimeResistanceComponent implements RuntimeComponent {
    private final int maximum;
    private int cycleResistance;
    private int remaining;

    public RuntimeResistanceComponent(int resistance) {
        maximum = cycleResistance = remaining = resistance;
    }

    public int getRemaining() { return remaining; }

    void restoreAfterCapture(boolean popped) {
        cycleResistance = popped ? maximum : Math.max(1, cycleResistance / 2);
        remaining = cycleResistance;
    }

    boolean wearDown(int amount) {
        int previous = remaining;
        remaining = Math.max(0, remaining - amount);
        return remaining < previous;
    }
}
