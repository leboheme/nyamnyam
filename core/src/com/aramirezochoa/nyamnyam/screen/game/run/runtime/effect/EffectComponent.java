package com.aramirezochoa.nyamnyam.screen.game.run.runtime.effect;

import com.aramirezochoa.nyamnyam.screen.game.run.runtime.ActorComponent;
/** Environmental effect identity for an actor-runtime effect. */
public final class EffectComponent implements ActorComponent {
    public enum Type { SPIKES, TORNADO }

    private final Type type;
    private float elapsedLifetime;

    public EffectComponent(Type type) {
        if (type == null) throw new IllegalArgumentException("Effect type is required");
        this.type = type;
    }

    public Type getType() { return type; }
    public float getElapsedLifetime() { return elapsedLifetime; }
    public void advance(float deltaTime) { elapsedLifetime += Math.max(0, deltaTime); }
}
