package com.aramirezochoa.nyamnyam.screen.game.run.runtime.projectile;

import com.aramirezochoa.nyamnyam.screen.game.run.actor.DirectionType;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Actor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.AttackComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.DamageLayer;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.MovementHandler;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RoomSimulationContext;

import java.util.Objects;
import java.util.function.BiPredicate;
import java.util.function.Consumer;

/** Controls flight limits and combat while physics integrates the projectile body. */
public final class ProjectileComponent implements MovementHandler {
    public enum FlightEnd { TARGET, TERRAIN, EXPIRED, INVALID_ORIGIN }

    private AttackComponent attack;
    private Consumer<FlightEnd> onEnd;
    private float range;
    private float lifetime;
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

    void launch(Actor actor, float vx, float vy, float range, float lifetime,
                int maxContacts, Consumer<FlightEnd> onEnd) {
        this.range = range;
        this.lifetime = lifetime;
        this.onEnd = onEnd;
        actor.getMotion().velocity.set(vx, vy);
        attack = actor.addComponent(new AttackComponent());
        attack.activateProjectile(vx < 0 ? DirectionType.LEFT : DirectionType.RIGHT, maxContacts);
    }

    @Override public float limitMovementTime(Actor actor, float deltaTime) {
        if (onEnd == null) return 0;
        resolveContacts(actor);
        if (onEnd == null) return 0;
        float duration = Math.min(deltaTime, lifetime - elapsedLifetime);
        float speed = actor.getMotion().velocity.len();
        if (speed > 0) duration = Math.min(duration, (range - travelledDistance) / speed);
        if (duration <= 0) finish(actor, FlightEnd.EXPIRED);
        return duration;
    }

    @Override public void onMovementStep(Actor actor, float dx, float dy, float deltaTime) {
        travelledDistance += (float) Math.sqrt(dx * dx + dy * dy);
        elapsedLifetime += deltaTime;
        resolveContacts(actor);
        if (travelledDistance >= range - 0.0001f || elapsedLifetime >= lifetime) {
            finish(actor, FlightEnd.EXPIRED);
        }
    }

    private void resolveContacts(Actor actor) {
        RoomSimulationContext.currentCombat().resolveAttack(actor, attack);
        if (!attack.hasContactsRemaining()) finish(actor, FlightEnd.TARGET);
    }

    @Override public void onTerrainContact(Actor actor, float normalX, float normalY) {
        finish(actor, FlightEnd.TERRAIN);
    }

    void finish(Actor actor, FlightEnd reason) {
        if (onEnd == null) return;
        Consumer<FlightEnd> callback = onEnd;
        onEnd = null;
        attack.close();
        actor.getMotion().velocity.setZero();
        actor.getCollision().active = false;
        callback.accept(reason);
    }

    @Override public void dispose() {
        source = null;
        onEnd = null;
    }
}
