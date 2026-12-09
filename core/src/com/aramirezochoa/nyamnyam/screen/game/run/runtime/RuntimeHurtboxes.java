package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.aramirezochoa.nyamnyam.screen.game.run.actor.DirectionType;
import com.badlogic.gdx.math.Rectangle;

import java.util.function.Predicate;

/** Holds the actor's vulnerable combat areas. */
public final class RuntimeHurtboxes implements RuntimeComponent {
    private final CombatShape[] zones;
    private final Predicate<RuntimeActor> enabled;

    public RuntimeHurtboxes(CombatShape... zones) {
        this(actor -> true, zones);
    }

    private RuntimeHurtboxes(Predicate<RuntimeActor> enabled, CombatShape... zones) {
        this.enabled = enabled;
        this.zones = zones.clone();
    }

    public static RuntimeHurtboxes body() {
        return body(actor -> true);
    }

    static RuntimeHurtboxes body(Predicate<RuntimeActor> enabled) {
        return new RuntimeHurtboxes(enabled, CombatShape.body());
    }

    public boolean isEnabled(RuntimeActor actor) { return size() > 0 && enabled.test(actor); }

    public int size() { return zones.length; }

    public void copyWorldBounds(RuntimeActor actor, int index, Rectangle output) {
        zones[index].copyWorldBounds(actor, DirectionType.RIGHT, output);
    }

    void placeShape(RuntimeActor actor, int index, CombatShape.Placed output) {
        zones[index].place(actor, DirectionType.RIGHT, output);
    }
}
