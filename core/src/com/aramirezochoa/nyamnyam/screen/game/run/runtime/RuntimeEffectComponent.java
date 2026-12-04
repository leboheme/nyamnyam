package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

/** Environmental effect identity for an actor-runtime effect. */
public final class RuntimeEffectComponent implements RuntimeComponent {
    public enum Type { SPIKES, TORNADO }

    private final Type type;
    private float elapsedLifetime;

    public RuntimeEffectComponent(Type type) {
        if (type == null) throw new IllegalArgumentException("Effect type is required");
        this.type = type;
    }

    public Type getType() { return type; }
    public float getElapsedLifetime() { return elapsedLifetime; }
    public void advance(float deltaTime) { elapsedLifetime += Math.max(0, deltaTime); }
}
