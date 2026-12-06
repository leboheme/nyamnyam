package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.aramirezochoa.nyamnyam.screen.game.run.actor.DirectionType;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.ObjectSet;

import java.util.function.Predicate;
import java.util.function.BiPredicate;

/** Owns an attack activation, including the targets it has already contacted. */
public final class RuntimeAttackComponent implements RuntimeComponent {
    private final ObjectSet<RuntimeActor> contacted = new ObjectSet<>();
    private RuntimeAttackBox box;
    private DirectionType direction;
    private Predicate<RuntimeActor> filter;
    private int maxContacts;
    private BiPredicate<RuntimeActor, RuntimeActor> deliver;

    public void activate(RuntimeAttackBox box, DirectionType direction, Predicate<RuntimeActor> filter,
                         int maxContacts, int damageHalves) {
        activate(box, direction, filter, maxContacts, (attacker, target) ->
                RuntimeExecutionContext.currentCombat().hit(attacker, target, damageHalves));
    }

    void activate(RuntimeAttackBox box, DirectionType direction, Predicate<RuntimeActor> filter,
                  int maxContacts, BiPredicate<RuntimeActor, RuntimeActor> deliver) {
        contacted.clear();
        this.box = box;
        this.direction = direction;
        this.filter = filter;
        this.maxContacts = maxContacts;
        this.deliver = deliver;
    }

    boolean hasContactsRemaining() { return box != null && contacted.size < maxContacts; }

    boolean canContact(RuntimeActor target) { return !contacted.contains(target) && filter.test(target); }

    float minOverlap() { return box.minOverlap(); }

    boolean deliverContact(RuntimeActor source, RuntimeActor target) {
        contacted.add(target);
        return deliver.test(source, target);
    }

    public int contactCount() { return contacted.size; }

    /** Copies the exact world-space box used for contact checks. */
    public boolean copyActiveBounds(RuntimeActor source, Rectangle output) {
        if (box == null) return false;
        box.copyWorldBounds(source, direction, output);
        return true;
    }

    public void close() {
        box = null;
        filter = null;
        deliver = null;
        contacted.clear();
    }

    @Override public void dispose() { close(); }
}
