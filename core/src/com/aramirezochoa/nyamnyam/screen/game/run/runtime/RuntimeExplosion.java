package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

/** A stationary explosion that applies its impact on spawn and expires after a fixed duration. */
public final class RuntimeExplosion implements RuntimeComponent {
    private final float duration;
    private float elapsed;

    RuntimeExplosion(float duration) {
        this.duration = duration;
    }

    @Override public void update(float deltaTime, RuntimeActor actor) {
        elapsed += deltaTime;
        if (elapsed >= duration) actor.getLifecycle().requestRemoval();
    }

    float getProgress() { return elapsed / duration; }
}
