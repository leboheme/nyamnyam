package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.aramirezochoa.nyamnyam.Constant;
import com.aramirezochoa.nyamnyam.screen.game.core.CollisionLayer;

/** Creates bubble actors without registering them in a world. */
public final class RuntimeBubbleFactory {
    private RuntimeBubbleFactory() { }

    public static RuntimeActor bubble(float x, float y, RuntimeBubbleContent content) {
        RuntimeActor actor = new RuntimeActor();
        actor.getTransform().set(x, y, Constant.CANDY_DIMENSION.x, Constant.CANDY_DIMENSION.y);
        actor.getCollision().layer = CollisionLayer.FREE;
        actor.getMotion().affectedByGravity = true;
        actor.addComponent(new RuntimeBubbleComponent(content));
        actor.syncCollisionBounds();
        return actor;
    }
}
