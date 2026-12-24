package com.aramirezochoa.nyamnyam.screen.game.run.runtime.projectile;

import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Actor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.ActorComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.DamageLayer;
import java.util.Objects;
import java.util.function.BiPredicate;

/** Projectile identity and transient combat data for an actor-runtime projectile. */
public final class ProjectileComponent implements ActorComponent {
    private final ProjectileType type;
    private final DamageLayer damageLayer;
    private final int damageHalves;
    private final float wear;
    private final BiPredicate<Actor, Actor> onDepleted;
    private Actor source;
    private float travelledDistance;
    private float elapsedLifetime;

    ProjectileComponent(ProjectileType type, Actor source, int damageHalves, float wear,
                        BiPredicate<Actor, Actor> onDepleted) {
        if (type == null) throw new IllegalArgumentException("Projectile type is required");
        this.type = type;
        this.damageLayer = Objects.requireNonNull(source.getComponent(DamageLayer.class),
                "Projectile source requires a damage layer");
        this.damageHalves = damageHalves;
        this.wear = wear;
        this.onDepleted = onDepleted;
        this.source = source;
    }

    public ProjectileType getType() { return type; }
    public DamageLayer getDamageLayer() { return damageLayer; }
    public int getDamageHalves() { return damageHalves; }
    public float getWear() { return wear; }
    public boolean onDepleted(Actor target) {
        return onDepleted != null && onDepleted.test(target, source);
    }
    public Actor getSource() { return source; }
    public float getTravelledDistance() { return travelledDistance; }
    public float getElapsedLifetime() { return elapsedLifetime; }

    public void advance(float distance, float deltaTime) {
        travelledDistance += Math.max(0, distance);
        elapsedLifetime += Math.max(0, deltaTime);
    }

    @Override public void dispose() { source = null; }
}
