package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.aramirezochoa.nyamnyam.screen.game.run.actor.DirectionType;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.ObjectSet;

import java.util.function.Predicate;
import java.util.function.BiPredicate;

/** Owns an attack activation, including the targets it has already contacted. */
public final class RuntimeAttackComponent implements RuntimeComponent {
    private final ObjectSet<RuntimeActor> contacted = new ObjectSet<>();
    private CombatShape shape;
    private DirectionType direction;
    private Predicate<RuntimeActor> filter;
    private int maxContacts;
    private BiPredicate<RuntimeActor, RuntimeActor> deliver;

    public void activate(CombatShape shape, DirectionType direction, Predicate<RuntimeActor> filter,
                         int maxContacts, int damageHalves) {
        activate(shape, direction, filter, maxContacts, (attacker, target) ->
                RuntimeExecutionContext.currentCombat().hit(attacker, target, damageHalves));
    }

    void activate(CombatShape shape, DirectionType direction, Predicate<RuntimeActor> filter,
                  int maxContacts, BiPredicate<RuntimeActor, RuntimeActor> deliver) {
        contacted.clear();
        this.shape = shape;
        this.direction = direction;
        this.filter = filter;
        this.maxContacts = maxContacts;
        this.deliver = deliver;
    }

    boolean hasContactsRemaining() { return shape != null && contacted.size < maxContacts; }

    boolean canContact(RuntimeActor target) { return !contacted.contains(target) && filter.test(target); }

    float minOverlap() { return shape.minOverlap(); }

    boolean deliverContact(RuntimeActor source, RuntimeActor target) {
        contacted.add(target);
        return deliver.test(source, target);
    }

    public int contactCount() { return contacted.size; }

    /** Copies the world-space rectangle enclosing the active attack. */
    public boolean copyActiveBounds(RuntimeActor source, Rectangle output) {
        if (shape == null) return false;
        shape.copyWorldBounds(source, direction, output);
        return true;
    }

    void placeShape(RuntimeActor source, CombatShape.Placed output) {
        shape.place(source, direction, output);
    }

    public void close() {
        shape = null;
        filter = null;
        deliver = null;
        contacted.clear();
    }

    @Override public void dispose() { close(); }
}
