package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.aramirezochoa.nyamnyam.Constant;
import com.aramirezochoa.nyamnyam.screen.game.core.CollisionLayer;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomMaterial;
import com.aramirezochoa.nyamnyam.screen.game.run.BubbleTerrain;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;

/** Creates bubble actors without registering them in a world. */
public final class RuntimeBubbleFactory {
    private RuntimeBubbleFactory() { }

    public static RuntimeActor bubble(float x, float y, RuntimeBubbleContent content,
                                      TextureAtlas atlas, RuntimeWorld world, BubbleTerrain terrain,
                                      RuntimePortalSystem portals) {
        RuntimeActor actor = new RuntimeActor();
        actor.getTransform().set(x, y, Constant.CANDY_DIMENSION.x, Constant.CANDY_DIMENSION.y);
        actor.getCollision().layer = CollisionLayer.FREE;
        actor.getCollision().material = RoomMaterial.REBOUND;
        actor.getMotion().affectedByGravity = true;
        actor.addComponent(new RuntimeBubbleComponent(content, world, terrain, portals));
        actor.addComponent(new RuntimeBubbleMotor(world));
        if (atlas != null) actor.setRenderer(new RuntimeBubbleRenderer(atlas));
        actor.syncCollisionBounds();
        return actor;
    }
}
