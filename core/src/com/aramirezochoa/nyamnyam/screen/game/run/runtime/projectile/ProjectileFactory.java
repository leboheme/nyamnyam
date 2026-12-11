package com.aramirezochoa.nyamnyam.screen.game.run.runtime.projectile;

import com.aramirezochoa.nyamnyam.Constant;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Actor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.CollisionLayer;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.BEAM_LOGICAL_HEIGHT;

/** Creates projectile actors without registering them in a world. */
public final class ProjectileFactory {
    private ProjectileFactory() { }

    public static Actor beam(float x, float y, boolean friendly, Actor source) {
        return projectile(ProjectileType.BEAM, x, y, Constant.BEAM_DIMENSION.x,
                BEAM_LOGICAL_HEIGHT, friendly, source);
    }

    public static Actor projectile(ProjectileType type, float x, float y,
                                          float width, float height, boolean friendly,
                                          Actor source) {
        Actor actor = new Actor();
        actor.getTransform().set(x, y, width, height);
        actor.getCollision().layer = friendly ? CollisionLayer.NONE : CollisionLayer.BOMB;
        actor.addComponent(new ProjectileComponent(type, friendly, source));
        actor.syncCollisionBounds();
        return actor;
    }
}
