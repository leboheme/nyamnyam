package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.aramirezochoa.nyamnyam.Constant;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.BEAM_LOGICAL_HEIGHT;

/** Creates projectile actors without registering them in a world. */
public final class RuntimeProjectileFactory {
    private RuntimeProjectileFactory() { }

    public static RuntimeActor beam(float x, float y, boolean friendly, RuntimeActor source) {
        return projectile(RuntimeProjectileType.BEAM, x, y, Constant.BEAM_DIMENSION.x,
                BEAM_LOGICAL_HEIGHT, friendly, source);
    }

    public static RuntimeActor projectile(RuntimeProjectileType type, float x, float y,
                                          float width, float height, boolean friendly,
                                          RuntimeActor source) {
        RuntimeActor actor = new RuntimeActor();
        actor.getTransform().set(x, y, width, height);
        actor.getCollision().layer = friendly ? CollisionLayer.NONE : CollisionLayer.BOMB;
        actor.addComponent(new RuntimeProjectileComponent(type, friendly, source));
        actor.syncCollisionBounds();
        return actor;
    }
}
