package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.aramirezochoa.nyamnyam.Constant;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomMaterial;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomAttractor;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomBubbleEmitter;
import com.aramirezochoa.nyamnyam.screen.game.run.BubbleTerrain;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;

import static com.aramirezochoa.nyamnyam.Constant.COLLISION_EPSILON;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.BUBBLE_EMISSION_SECONDS;

/** Composes bubbles and their authored emitters and attraction foci. */
public final class RuntimeBubbleFactory {
    private RuntimeBubbleFactory() { }

    public static RuntimeActor bubble(float x, float y, RuntimeBubbleType type,
                                      TextureAtlas atlas, RuntimeWorld world, BubbleTerrain terrain) {
        RuntimeActor actor = new RuntimeActor();
        actor.getTransform().set(x, y, Constant.CANDY_DIMENSION.x, Constant.CANDY_DIMENSION.y);
        actor.getCollision().layer = CollisionLayer.FREE;
        actor.getCollision().material = RoomMaterial.REBOUND;
        actor.getMotion().affectedByGravity = true;
        actor.addComponent(new RuntimeBubbleComponent(type, world, terrain));
        actor.addComponent(new RuntimeBubbleMotor(world));
        actor.addComponent(RuntimeHurtboxes.body());
        if (atlas != null) actor.setRenderer(new RuntimeBubbleRenderer(atlas));
        actor.syncCollisionBounds();
        return actor;
    }

    public static void addFocus(RuntimeWorld world, RoomAttractor focus) {
        RuntimeActor actor = new RuntimeActor();
        float width = focus.getAreaWidth(), height = focus.getAreaHeight();
        actor.getTransform().set(focus.getX() - width / 2, focus.getY() - height / 2,
                width, height);
        actor.getCollision().active = false;
        actor.addComponent(new RuntimeBubbleFocus());
        world.add(actor);
    }

    public static void addEmitter(RuntimeWorld world, RoomBubbleEmitter emitter,
                             BubbleTerrain terrain, TextureAtlas atlas) {
        float width = Constant.CANDY_DIMENSION.x;
        float height = Constant.CANDY_DIMENSION.y;
        int dx = emitter.direction.x, dy = emitter.direction.y;
        float cx = emitter.x + (dx == 0 ? emitter.length / 2 : 0);
        float cy = emitter.y + (dx != 0 ? emitter.length / 2 : 0);
        RuntimeActor actor = new RuntimeActor();
        actor.getTransform().set(cx - width / 2 + dx * (width / 2 + COLLISION_EPSILON),
                cy - height / 2 + dy * (height / 2 + COLLISION_EPSILON), width, height);
        actor.getCollision().active = false;
        float interval = emitter.intervalSeconds == null ? BUBBLE_EMISSION_SECONDS : emitter.intervalSeconds;
        actor.addComponent(new RuntimeBubbleEmitter(world, terrain, atlas, dx, dy, interval));
        world.add(actor);
    }
}
