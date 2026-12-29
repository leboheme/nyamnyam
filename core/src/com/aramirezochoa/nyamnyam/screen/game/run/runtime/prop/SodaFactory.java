package com.aramirezochoa.nyamnyam.screen.game.run.runtime.prop;

import com.aramirezochoa.nyamnyam.media.MediaManager;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Actor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.CollisionLayer;
import com.aramirezochoa.nyamnyam.screen.game.room.TerrainCollisionProfile;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.*;

/** Composes a placed soda with physical movement and its independent fuse. */
public final class SodaFactory {
    private SodaFactory() { }

    public static Actor create(float x, float y, TextureAtlas atlas, MediaManager media) {
        Actor actor = new Actor();
        actor.getTransform().set(x, y, SODA_BODY_WIDTH, SODA_BODY_HEIGHT);
        actor.getCollision().layer = CollisionLayer.BOMB;
        actor.getCollision().displaceable = true;
        actor.getCollision().terrainProfile = TerrainCollisionProfile.SOLID_ONLY;
        actor.getMotion().affectedByGravity = true;
        actor.getMotion().pushVelocityFactor = SODA_PUSH_VELOCITY_FACTOR;
        actor.getMotion().terrainFrictionFactor = SODA_TERRAIN_FRICTION_FACTOR;
        SodaComponent soda = actor.addComponent(new SodaComponent(atlas, media));
        actor.setRenderer(soda);
        actor.syncCollisionBounds();
        return actor;
    }
}
