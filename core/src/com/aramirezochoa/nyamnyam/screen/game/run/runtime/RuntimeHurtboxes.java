package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.badlogic.gdx.math.Rectangle;

import java.util.function.Predicate;

/** Holds vulnerable rectangles in actor-local pixel coordinates. */
public final class RuntimeHurtboxes implements RuntimeComponent {
    private final Rectangle[] zones;
    private final Predicate<RuntimeActor> enabled;
    private final boolean followsBody;

    public RuntimeHurtboxes(Rectangle... zones) {
        this(actor -> true, false, zones);
    }

    private RuntimeHurtboxes(Predicate<RuntimeActor> enabled, boolean followsBody, Rectangle... zones) {
        this.enabled = enabled;
        this.followsBody = followsBody;
        this.zones = new Rectangle[zones.length];
        for (int i = 0; i < zones.length; i++) this.zones[i] = new Rectangle(zones[i]);
    }

    public static RuntimeHurtboxes body() {
        return body(actor -> true);
    }

    static RuntimeHurtboxes body(Predicate<RuntimeActor> enabled) {
        return new RuntimeHurtboxes(enabled, true);
    }

    public boolean isEnabled(RuntimeActor actor) { return size() > 0 && enabled.test(actor); }

    public int size() { return followsBody ? 1 : zones.length; }

    public void copyWorldBounds(RuntimeActor actor, int index, Rectangle output) {
        if (followsBody) {
            output.set(actor.getCollision().bounds);
            return;
        }
        Rectangle zone = zones[index];
        var position = actor.getTransform().position;
        output.set(position.x + zone.x, position.y + zone.y, zone.width, zone.height);
    }
}
