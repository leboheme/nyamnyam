package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.badlogic.gdx.graphics.g2d.TextureAtlas;

/** Applies wear and attempts capture for actors that can be trapped in bubbles. */
public final class RuntimeWearReceiver implements RuntimeComponent {
    private final TextureAtlas atlas;
    private final boolean capturable;

    public RuntimeWearReceiver(TextureAtlas atlas, boolean capturable) {
        this.atlas = atlas;
        this.capturable = capturable;
    }

    boolean receiveWear(RuntimeActor owner, RuntimeActor source, int amount) {
        RuntimeResistanceComponent resistance = owner.getComponent(RuntimeResistanceComponent.class);
        if (amount <= 0 || resistance == null) return false;

        int previous = resistance.getRemaining();
        int remaining = resistance.wearDown(amount);
        boolean captured = capturable && remaining == 0 && RuntimeBubbleCapture.trap(owner, source, atlas);
        return remaining < previous || captured;
    }
}
