package com.aramirezochoa.nyamnyam.screen.game.run;

import com.aramirezochoa.nyamnyam.Constant;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomBubbleEmitter;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomInstance;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeBubbleContent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeBubbleComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeBubbleFactory;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeActor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeWorld;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;

/** Timed actor-runtime bubble emissions; movement and contacts belong to bubble systems. */
final class RoomBubbleEmitterService {
    private final RoomInstance room;
    private final RuntimeWorld world;
    private final BubbleTerrain terrain;
    private final TextureAtlas textureAtlas;
    private float timer = PrototypeBalance.BUBBLE_EMISSION_SECONDS;

    RoomBubbleEmitterService(RoomInstance room, RuntimeWorld world, BubbleTerrain terrain,
                             TextureAtlas textureAtlas) {
        this.room = room;
        this.world = world;
        this.terrain = terrain;
        this.textureAtlas = textureAtlas;
    }

    void update(float deltaTime) {
        timer -= deltaTime;
        if (timer > 0) return;
        timer = PrototypeBalance.BUBBLE_EMISSION_SECONDS;
        for (RoomBubbleEmitter emitter : room.getBubbleEmitters()) {
            float width = Constant.CANDY_DIMENSION.x, height = Constant.CANDY_DIMENSION.y;
            int dx = emitter.direction.x, dy = emitter.direction.y;
            float cx = emitter.x + (dx == 0 ? emitter.length / 2 : 0);
            float cy = emitter.y + (dx != 0 ? emitter.length / 2 : 0);
            float x = cx - width / 2 + dx * (width / 2 + 0.01f);
            float y = cy - height / 2 + dy * (height / 2 + 0.01f);
            if (!terrain.canOccupy(x, y, width, height)) continue;
            RuntimeActor bubble = RuntimeBubbleFactory.bubble(x, y, RuntimeBubbleContent.EMPTY,
                    textureAtlas);
            float impulseX = dx * PrototypeBalance.BUBBLE_ATTRACTION_SPEED;
            float impulseY = dy * PrototypeBalance.BUBBLE_ATTRACTION_SPEED;
            bubble.getComponent(RuntimeBubbleComponent.class).getImpulse().set(impulseX, impulseY);
            bubble.getMotion().velocity.set(impulseX, impulseY);
            bubble.getMotion().inertia.set(impulseX, impulseY);
            world.add(bubble);
        }
    }

}
