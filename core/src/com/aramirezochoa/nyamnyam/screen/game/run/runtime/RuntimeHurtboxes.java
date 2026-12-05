package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.badlogic.gdx.math.Rectangle;

/** Holds vulnerable rectangles in actor-local pixel coordinates. */
public final class RuntimeHurtboxes implements RuntimeComponent {
    private final Rectangle[] zones;

    public RuntimeHurtboxes(Rectangle... zones) {
        this.zones = new Rectangle[zones.length];
        for (int i = 0; i < zones.length; i++) this.zones[i] = new Rectangle(zones[i]);
    }

    public int size() { return zones.length; }

    public void copyWorldBounds(RuntimeActor actor, int index, Rectangle output) {
        Rectangle zone = zones[index];
        var position = actor.getTransform().position;
        output.set(position.x + zone.x, position.y + zone.y, zone.width, zone.height);
    }
}
