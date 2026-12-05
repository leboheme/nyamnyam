package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.badlogic.gdx.math.Rectangle;

import java.util.function.Predicate;

/** Holds vulnerable rectangles in actor-local pixel coordinates. */
public final class RuntimeHurtboxes implements RuntimeComponent {
    private final Rectangle[] zones;
    private final Predicate<RuntimeActor> enabled;

    public RuntimeHurtboxes(Rectangle... zones) {
        this(actor -> true, zones);
    }

    RuntimeHurtboxes(Predicate<RuntimeActor> enabled, Rectangle... zones) {
        this.enabled = enabled;
        this.zones = new Rectangle[zones.length];
        for (int i = 0; i < zones.length; i++) this.zones[i] = new Rectangle(zones[i]);
    }

    public static RuntimeHurtboxes body(RuntimeActor actor) {
        return new RuntimeHurtboxes(bodyZone(actor));
    }

    static Rectangle bodyZone(RuntimeActor actor) {
        var size = actor.getTransform().size;
        return new Rectangle(0, 0, size.x, size.y);
    }

    public boolean isEnabled(RuntimeActor actor) { return zones.length > 0 && enabled.test(actor); }

    public int size() { return zones.length; }

    public void copyWorldBounds(RuntimeActor actor, int index, Rectangle output) {
        Rectangle zone = zones[index];
        var position = actor.getTransform().position;
        output.set(position.x + zone.x, position.y + zone.y, zone.width, zone.height);
    }
}
