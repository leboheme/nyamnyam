package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.aramirezochoa.nyamnyam.screen.game.run.actor.DirectionType;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.ObjectSet;

import java.util.function.Predicate;
import java.util.function.BiPredicate;

/** Delivers each activation's contacts once per target through the room's combat rules. */
public final class RuntimeAttackComponent implements RuntimeComponent {
    private final ObjectSet<RuntimeActor> contacted = new ObjectSet<>();
    private final Rectangle worldBounds = new Rectangle();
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

    /** Resolves new contacts and returns the number of effects accepted in this evaluation. */
    public int evaluate(RuntimeActor source) {
        if (contacted.size >= maxContacts || !source.getLifecycle().isActive() || !source.getCollision().active
                || !copyActiveBounds(source, worldBounds)) return 0;
        Array<RuntimeActor> actors = RuntimeExecutionContext.currentWorld().getActors();
        int accepted = 0;
        for (int i = 0; i < actors.size && contacted.size < maxContacts; i++) {
            RuntimeActor target = actors.get(i);
            if (target == source || !target.getLifecycle().isActive() || !target.getCollision().active
                    || contacted.contains(target) || !filter.test(target) || !box.reaches(worldBounds, target)) continue;
            contacted.add(target);
            if (deliver.test(source, target)) accepted++;
        }
        return accepted;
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
