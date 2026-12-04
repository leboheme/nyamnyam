package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.aramirezochoa.nyamnyam.Constant;
import com.aramirezochoa.nyamnyam.screen.game.core.CollisionLayer;

/** Creates drop actors without registering them in a world. */
public final class RuntimeDropFactory {
    private RuntimeDropFactory() { }

    public static RuntimeActor drop(float x, float y, RuntimeDropComponent.Kind kind, int typeId) {
        RuntimeActor actor = new RuntimeActor();
        actor.getTransform().set(x, y, Constant.CANDY_DIMENSION.x, Constant.CANDY_DIMENSION.y);
        actor.getCollision().layer = CollisionLayer.FREE;
        actor.getMotion().affectedByGravity = true;
        actor.addComponent(new RuntimeDropComponent(kind, typeId));
        actor.syncCollisionBounds();
        return actor;
    }
}
