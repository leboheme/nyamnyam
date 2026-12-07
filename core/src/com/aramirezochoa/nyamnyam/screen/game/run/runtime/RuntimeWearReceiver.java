package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.badlogic.gdx.graphics.g2d.TextureAtlas;

import java.util.function.ObjIntConsumer;

/** Applies wear and attempts capture for actors that can be trapped in bubbles. */
public final class RuntimeWearReceiver implements RuntimeComponent {
    private final TextureAtlas atlas;
    private final boolean capturable;
    private ObjIntConsumer<RuntimeActor> wearReaction;

    public RuntimeWearReceiver(TextureAtlas atlas, boolean capturable) {
        this.atlas = atlas;
        this.capturable = capturable;
    }

    /** Receives the source and remaining resistance after wear leaves the actor free. */
    public void onWear(ObjIntConsumer<RuntimeActor> reaction) { wearReaction = reaction; }

    boolean receiveWear(RuntimeActor owner, RuntimeActor source, int amount) {
        RuntimeResistanceComponent resistance = owner.getComponent(RuntimeResistanceComponent.class);
        if (amount <= 0 || resistance == null) return false;

        int previous = resistance.getRemaining();
        int remaining = resistance.wearDown(amount);
        if (capturable && remaining == 0 && RuntimeBubbleCapture.trap(owner, source, atlas)) return true;

        boolean reduced = remaining < previous;
        if (reduced && wearReaction != null) wearReaction.accept(source, remaining);
        return reduced;
    }
}
