package com.aramirezochoa.nyamnyam.screen.game.run.runtime.projectile;

import com.aramirezochoa.nyamnyam.Constant;
import com.aramirezochoa.nyamnyam.screen.game.room.TerrainCollisionProfile;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Actor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.bubble.BubbleCapture;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import java.util.function.BiPredicate;

/** Creates projectile actors without registering them in a world. */
public final class ProjectileFactory {
    private ProjectileFactory() { }

    public static Actor beam(float x, float y, Actor source, float wear, TextureAtlas atlas) {
        return projectile(ProjectileType.BEAM, x, y, Constant.BEAM_DIMENSION.x,
                Constant.BEAM_DIMENSION.y, source, 0, wear,
                (target, captor) -> BubbleCapture.trap(target, captor, atlas));
    }

    public static Actor projectile(ProjectileType type, float x, float y, float width, float height,
                                   Actor source, int damageHalves, float wear,
                                   BiPredicate<Actor, Actor> onDepleted) {
        Actor actor = new Actor();
        actor.getCollision().terrainProfile = TerrainCollisionProfile.SOLID_ONLY;
        actor.getCollision().terrainOnly = true;
        actor.getTransform().set(x, y, width, height);
        actor.addComponent(new ProjectileComponent(type, source, damageHalves, wear, onDepleted));
        actor.syncCollisionBounds();
        return actor;
    }
}
