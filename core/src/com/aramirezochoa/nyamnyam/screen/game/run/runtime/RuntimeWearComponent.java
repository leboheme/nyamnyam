package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

/** Tracks how much wear a creature can take before its FSM enters stun. */
public final class RuntimeWearComponent implements RuntimeComponent {
    private final int threshold;
    private final float stunSeconds;
    private int remaining;
    private Runnable onStun;

    public RuntimeWearComponent(int threshold, float stunSeconds) {
        if (threshold <= 0 || !Float.isFinite(stunSeconds) || stunSeconds <= 0) {
            throw new IllegalArgumentException("Wear threshold and stun duration must be positive");
        }
        this.threshold = threshold;
        this.stunSeconds = stunSeconds;
        remaining = threshold;
    }

    public int getRemaining() { return remaining; }
    public float getStunSeconds() { return stunSeconds; }

    public void onStun(Runnable transition) { onStun = transition; }

    boolean apply(int power) {
        if (power <= 0 || remaining == 0) return false;
        remaining = Math.max(0, remaining - power);
        if (remaining == 0) onStun.run();
        return true;
    }

    public void reset() { remaining = threshold; }

    @Override public void dispose() { onStun = null; }
}
