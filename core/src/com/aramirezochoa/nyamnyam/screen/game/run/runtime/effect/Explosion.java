package com.aramirezochoa.nyamnyam.screen.game.run.runtime.effect;

import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Actor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.ActorComponent;
/** A stationary explosion that applies its impact on spawn and expires after a fixed duration. */
public final class Explosion implements ActorComponent {
    private final float duration;
    private float elapsed;

    Explosion(float duration) {
        this.duration = duration;
    }

    @Override public void update(float deltaTime, Actor actor) {
        elapsed += deltaTime;
        if (elapsed >= duration) actor.getLifecycle().requestRemoval();
    }

    float getProgress() { return elapsed / duration; }
}
