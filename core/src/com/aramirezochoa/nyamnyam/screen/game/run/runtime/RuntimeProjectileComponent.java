package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

/** Projectile identity and transient combat data for an actor-runtime projectile. */
public final class RuntimeProjectileComponent implements RuntimeComponent {
    private final RuntimeProjectileType type;
    private final boolean friendly;
    private RuntimeActor source;
    private float travelledDistance;
    private float elapsedLifetime;

    public RuntimeProjectileComponent(RuntimeProjectileType type, boolean friendly, RuntimeActor source) {
        if (type == null) throw new IllegalArgumentException("Projectile type is required");
        this.type = type;
        this.friendly = friendly;
        this.source = source;
    }

    public RuntimeProjectileType getType() { return type; }
    public boolean isFriendly() { return friendly; }
    public RuntimeActor getSource() { return source; }
    public float getTravelledDistance() { return travelledDistance; }
    public float getElapsedLifetime() { return elapsedLifetime; }

    public void advance(float distance, float deltaTime) {
        travelledDistance += Math.max(0, distance);
        elapsedLifetime += Math.max(0, deltaTime);
    }

    @Override public void dispose() { source = null; }
}
