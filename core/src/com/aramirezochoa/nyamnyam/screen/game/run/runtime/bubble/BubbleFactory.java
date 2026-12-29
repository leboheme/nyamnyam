package com.aramirezochoa.nyamnyam.screen.game.run.runtime.bubble;

import com.aramirezochoa.nyamnyam.Constant;
import com.aramirezochoa.nyamnyam.screen.game.room.CollisionWorld;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomAttractor;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomBubbleEmitter;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomMaterial;
import com.aramirezochoa.nyamnyam.screen.game.room.TerrainCollisionProfile;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Actor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.ActorWorld;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.CollisionLayer;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Hurtboxes;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;

import static com.aramirezochoa.nyamnyam.Constant.COLLISION_EPSILON;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.BUBBLE_EMISSION_SECONDS;

/** Composes bubbles and their authored emitters and attraction foci. */
public final class BubbleFactory {
    private BubbleFactory() { }

    public static Actor bubble(float x, float y, BubbleType type,
                                      TextureAtlas atlas, ActorWorld world, CollisionWorld terrain) {
        Actor actor = new Actor();
        actor.getTransform().set(x, y, Constant.BUBBLE_DIMENSION.x, Constant.BUBBLE_DIMENSION.y);
        actor.getCollision().layer = CollisionLayer.FREE;
        actor.getCollision().material = RoomMaterial.REBOUND;
        actor.getCollision().terrainProfile = TerrainCollisionProfile.SOLID_ONLY;
        actor.getMotion().affectedByGravity = true;
        actor.addComponent(new BubbleComponent(type, world, terrain));
        actor.addComponent(new BubbleMotor(world));
        actor.addComponent(Hurtboxes.body());
        if (atlas != null) actor.setRenderer(new BubbleRenderer(atlas));
        actor.syncCollisionBounds();
        return actor;
    }

    public static void addFocus(ActorWorld world, RoomAttractor focus) {
        Actor actor = new Actor();
        float width = focus.getAreaWidth(), height = focus.getAreaHeight();
        actor.getTransform().set(focus.getX() - width / 2, focus.getY() - height / 2,
                width, height);
        actor.getCollision().active = false;
        actor.addComponent(new BubbleFocus());
        world.add(actor);
    }

    public static void addEmitter(ActorWorld world, RoomBubbleEmitter emitter,
                             CollisionWorld terrain, TextureAtlas atlas) {
        float width = Constant.BUBBLE_DIMENSION.x;
        float height = Constant.BUBBLE_DIMENSION.y;
        int dx = emitter.direction.x, dy = emitter.direction.y;
        float cx = emitter.x + (dx == 0 ? emitter.length / 2 : 0);
        float cy = emitter.y + (dx != 0 ? emitter.length / 2 : 0);
        Actor actor = new Actor();
        actor.getTransform().set(cx - width / 2 + dx * (width / 2 + COLLISION_EPSILON),
                cy - height / 2 + dy * (height / 2 + COLLISION_EPSILON), width, height);
        actor.getCollision().active = false;
        float interval = emitter.intervalSeconds == null ? BUBBLE_EMISSION_SECONDS : emitter.intervalSeconds;
        actor.addComponent(new BubbleEmitterComponent(world, terrain, atlas, dx, dy, interval));
        world.add(actor);
    }
}
