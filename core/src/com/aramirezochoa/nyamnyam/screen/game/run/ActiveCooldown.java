package com.aramirezochoa.nyamnyam.screen.game.run;

/** Time until the run's active ability can be used again. */
public final class ActiveCooldown {
    private float duration;
    private float remaining;

    public void start(float seconds) {
        duration = remaining = seconds;
    }

    public void advance(float deltaTime) {
        remaining = Math.max(0, remaining - deltaTime);
    }

    public boolean isReady() { return remaining == 0; }

    public float progress() { return isReady() ? 1f : 1f - remaining / duration; }
}
