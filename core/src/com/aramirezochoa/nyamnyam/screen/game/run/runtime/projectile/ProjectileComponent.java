package com.aramirezochoa.nyamnyam.screen.game.run.runtime.projectile;

import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Actor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.ActorComponent;
/** Projectile identity and transient combat data for an actor-runtime projectile. */
public final class ProjectileComponent implements ActorComponent {
    private final ProjectileType type;
    private final boolean friendly;
    private Actor source;
    private float travelledDistance;
    private float elapsedLifetime;

    public ProjectileComponent(ProjectileType type, boolean friendly, Actor source) {
        if (type == null) throw new IllegalArgumentException("Projectile type is required");
        this.type = type;
        this.friendly = friendly;
        this.source = source;
    }

    public ProjectileType getType() { return type; }
    public boolean isFriendly() { return friendly; }
    public Actor getSource() { return source; }
    public float getTravelledDistance() { return travelledDistance; }
    public float getElapsedLifetime() { return elapsedLifetime; }

    public void advance(float distance, float deltaTime) {
        travelledDistance += Math.max(0, distance);
        elapsedLifetime += Math.max(0, deltaTime);
    }

    @Override public void dispose() { source = null; }
}
