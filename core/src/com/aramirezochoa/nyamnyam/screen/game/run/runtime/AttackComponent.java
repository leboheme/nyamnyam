package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.aramirezochoa.nyamnyam.screen.game.run.actor.DirectionType;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.ObjectMap;
import com.badlogic.gdx.utils.ObjectSet;
import java.util.function.BiPredicate;
import java.util.function.Predicate;

/** Owns an attack activation, including the targets it has already contacted. */
public final class AttackComponent implements ActorComponent {
    private final ObjectSet<Actor> contacted = new ObjectSet<>();
    private ObjectMap<Actor, Double> contactCooldowns;
    private double contactTime;
    private CombatShape shape;
    private DirectionType direction;
    private Predicate<Actor> filter;
    private int maxContacts;
    private BiPredicate<Actor, Actor> deliver;

    /** A continuous contact attack can hit each creature again after its own cooldown. */
    public void activateContact(CombatShape shape) {
        close();
        this.shape = shape;
        direction = DirectionType.RIGHT;
        contactCooldowns = new ObjectMap<>();
        contactTime = 0;
    }

    @Override public void update(float deltaTime, Actor actor) {
        if (contactCooldowns == null) return;
        contactTime += deltaTime;
        var entries = contactCooldowns.entries();
        while (entries.hasNext()) {
            var entry = entries.next();
            if (entry.value <= contactTime || !entry.key.getLifecycle().isActive()) entries.remove();
        }
    }

    boolean isContactActive() { return contactCooldowns != null; }

    boolean canHitByContact(Actor target) {
        return !contactCooldowns.containsKey(target);
    }

    void startContactCooldown(Actor target, float seconds) {
        if (seconds > 0) contactCooldowns.put(target, contactTime + seconds);
    }

    public void activateProjectile(DirectionType direction, int maxContacts) {
        activate(CombatShape.body(), direction, target -> true, maxContacts, (projectile, target) ->
                RoomSimulationContext.currentCombat().resolveProjectileImpact(projectile, target));
    }

    public void activate(CombatShape shape, DirectionType direction, Predicate<Actor> filter,
                         int maxContacts, int damageHalves) {
        activate(shape, direction, filter, maxContacts, (attacker, target) ->
                RoomSimulationContext.currentCombat().hit(attacker, target, damageHalves));
    }

    public void activate(CombatShape shape, DirectionType direction, Predicate<Actor> filter,
                  int maxContacts, BiPredicate<Actor, Actor> deliver) {
        close();
        this.shape = shape;
        this.direction = direction;
        this.filter = filter;
        this.maxContacts = maxContacts;
        this.deliver = deliver;
    }

    public boolean hasContactsRemaining() { return shape != null && contacted.size < maxContacts; }

    boolean canContact(Actor target) { return !contacted.contains(target) && filter.test(target); }

    float minOverlap() { return shape.minOverlap(); }

    boolean deliverContact(Actor source, Actor target) {
        if (!deliver.test(source, target)) return false;
        contacted.add(target);
        return true;
    }

    public int contactCount() { return contacted.size; }

    /** Copies the world-space rectangle enclosing the active attack. */
    public boolean copyActiveBounds(Actor source, Rectangle output) {
        if (shape == null) return false;
        shape.copyWorldBounds(source, direction, output);
        return true;
    }

    void placeShape(Actor source, CombatShape.Placed output) {
        shape.place(source, direction, output);
    }

    public void close() {
        shape = null;
        contactCooldowns = null;
        maxContacts = 0;
        filter = null;
        deliver = null;
        contacted.clear();
    }

    @Override public void dispose() { close(); }
}
