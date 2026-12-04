package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.aramirezochoa.nyamnyam.Constant;
import com.aramirezochoa.nyamnyam.screen.game.core.CollisionLayer;

/** Creates environmental effect actors without registering them in a world. */
public final class RuntimeEffectFactory {
    private RuntimeEffectFactory() { }

    public static RuntimeActor spikes(float x, float y) {
        return effect(RuntimeEffectComponent.Type.SPIKES, x, y,
                Constant.SPIKE_DIMENSION.x, Constant.SPIKE_DIMENSION.y);
    }

    public static RuntimeActor tornado(float x, float y) {
        return effect(RuntimeEffectComponent.Type.TORNADO, x, y,
                Constant.TORNADO_DIMENSION.x, Constant.TORNADO_DIMENSION.y);
    }

    private static RuntimeActor effect(RuntimeEffectComponent.Type type, float x, float y,
                                       float width, float height) {
        RuntimeActor actor = new RuntimeActor();
        actor.getTransform().set(x, y, width, height);
        actor.getCollision().layer = CollisionLayer.BOMB;
        actor.addComponent(new RuntimeEffectComponent(type));
        actor.syncCollisionBounds();
        return actor;
    }
}
