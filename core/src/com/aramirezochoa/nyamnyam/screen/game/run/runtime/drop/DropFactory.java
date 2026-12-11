package com.aramirezochoa.nyamnyam.screen.game.run.runtime.drop;

import com.aramirezochoa.nyamnyam.media.MediaManager;
import com.aramirezochoa.nyamnyam.screen.game.room.CollisionWorld;
import com.aramirezochoa.nyamnyam.screen.game.run.PickupType;
import com.aramirezochoa.nyamnyam.screen.game.run.ToothHealth;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Actor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.CollisionLayer;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.SpriteRenderer;
import com.badlogic.gdx.graphics.g2d.TextureRegion;

/** Creates a reward actor in its initial or restored phase. */
public final class DropFactory {
    private DropFactory() { }

    public static Actor create(float x, float y, float size, float vx, float vy,
                                      String foodId, PickupType tooth, TextureRegion image, boolean landed,
                                      CollisionWorld terrain, ToothHealth health, MediaManager media) {
        Actor actor = new Actor();
        actor.getTransform().set(x, y, size, size);
        actor.getCollision().layer = CollisionLayer.FREE;
        actor.getCollision().active = landed;
        actor.getCollision().displaceable = landed;
        actor.getMotion().affectedByGravity = landed;
        actor.getMotion().velocity.set(vx, vy);
        actor.addComponent(new DropComponent(foodId, tooth, landed, terrain, health, media));
        if (image != null) actor.setRenderer(new SpriteRenderer(image));
        actor.syncCollisionBounds();
        return actor;
    }
}
