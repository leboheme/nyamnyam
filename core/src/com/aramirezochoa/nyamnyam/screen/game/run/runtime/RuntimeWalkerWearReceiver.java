package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.aramirezochoa.nyamnyam.screen.game.run.creatures.RuntimeWalkerController;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;

/** Gives the Walker variants a reaction to accepted shots that leave them free. */
public final class RuntimeWalkerWearReceiver implements RuntimeWearReceiver {
    private final RuntimeBubbleCaptureReceiver capture;
    private final RuntimeWalkerController controller;

    public RuntimeWalkerWearReceiver(TextureAtlas atlas, RuntimeWalkerController controller, boolean capturable) {
        capture = capturable ? new RuntimeBubbleCaptureReceiver(atlas) : null;
        this.controller = controller;
    }

    @Override public boolean receiveWear(RuntimeActor owner, RuntimeActor source, int amount) {
        if (capture == null) {
            if (amount <= 0) return false;
            owner.getComponent(RuntimeResistanceComponent.class).wearDown(amount);
            controller.reactToImpact(source);
            return true;
        }
        if (!capture.receiveWear(owner, source, amount)) return false;
        if (!owner.getLifecycle().isActive()) controller.resetAfterCapture();
        else controller.reactToImpact(source);
        return true;
    }
}
