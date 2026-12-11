package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.aramirezochoa.nyamnyam.screen.game.run.actor.DirectionType;
import com.badlogic.gdx.math.Rectangle;

import java.util.function.Predicate;

/** Holds the actor's vulnerable combat areas. */
public final class Hurtboxes implements ActorComponent {
    private final CombatShape[] zones;
    private final Predicate<Actor> enabled;

    public Hurtboxes(CombatShape... zones) {
        this(actor -> true, zones);
    }

    private Hurtboxes(Predicate<Actor> enabled, CombatShape... zones) {
        this.enabled = enabled;
        this.zones = zones.clone();
    }

    public static Hurtboxes body() {
        return body(actor -> true);
    }

    public static Hurtboxes body(Predicate<Actor> enabled) {
        return new Hurtboxes(enabled, CombatShape.body());
    }

    public boolean isEnabled(Actor actor) { return size() > 0 && enabled.test(actor); }

    public int size() { return zones.length; }

    public void copyWorldBounds(Actor actor, int index, Rectangle output) {
        zones[index].copyWorldBounds(actor, DirectionType.RIGHT, output);
    }

    void placeShape(Actor actor, int index, CombatShape.Placed output) {
        zones[index].place(actor, DirectionType.RIGHT, output);
    }
}
