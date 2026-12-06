package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.aramirezochoa.nyamnyam.Constant;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomBubbleEmitter;
import com.aramirezochoa.nyamnyam.screen.game.run.BubbleTerrain;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.BUBBLE_ATTRACTION_SPEED;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.BUBBLE_EMISSION_SECONDS;

/** The timer and outlet of one authored bubble emitter. */
public final class RuntimeBubbleEmitter implements RuntimeComponent {
    private final RuntimeWorld world;
    private final BubbleTerrain terrain;
    private final TextureAtlas atlas;
    private final int dx, dy;
    private final float intervalSeconds;
    private float remaining;

    private RuntimeBubbleEmitter(RuntimeWorld world, BubbleTerrain terrain,
                                 TextureAtlas atlas, int dx, int dy, float intervalSeconds) {
        this.world = world;
        this.terrain = terrain;
        this.atlas = atlas;
        this.dx = dx;
        this.dy = dy;
        this.intervalSeconds = intervalSeconds;
        remaining = intervalSeconds;
    }

    public static void addTo(RuntimeWorld world, RoomBubbleEmitter emitter,
                             BubbleTerrain terrain, TextureAtlas atlas) {
        float width = Constant.CANDY_DIMENSION.x;
        float height = Constant.CANDY_DIMENSION.y;
        int dx = emitter.direction.x, dy = emitter.direction.y;
        float cx = emitter.x + (dx == 0 ? emitter.length / 2 : 0);
        float cy = emitter.y + (dx != 0 ? emitter.length / 2 : 0);
        RuntimeActor actor = new RuntimeActor();
        actor.getTransform().set(cx - width / 2 + dx * (width / 2 + 0.01f),
                cy - height / 2 + dy * (height / 2 + 0.01f), width, height);
        actor.getCollision().active = false;
        float interval = emitter.intervalSeconds == null ? BUBBLE_EMISSION_SECONDS : emitter.intervalSeconds;
        actor.addComponent(new RuntimeBubbleEmitter(world, terrain, atlas, dx, dy, interval));
        world.add(actor);
    }

    @Override public void update(float deltaTime, RuntimeActor actor) {
        remaining -= deltaTime;
        if (remaining > 0) return;
        remaining = intervalSeconds;

        RuntimeTransform outlet = actor.getTransform();
        float x = outlet.position.x, y = outlet.position.y;
        if (!terrain.canOccupy(x, y, outlet.size.x, outlet.size.y)) return;
        RuntimeActor bubble = RuntimeBubbleFactory.bubble(x, y, RuntimeBubbleContent.EMPTY,
                atlas, world, terrain);
        float impulseX = dx * BUBBLE_ATTRACTION_SPEED;
        float impulseY = dy * BUBBLE_ATTRACTION_SPEED;
        bubble.getComponent(RuntimeBubbleMotor.class).getImpulse().set(impulseX, impulseY);
        bubble.getMotion().velocity.set(impulseX, impulseY);
        bubble.getMotion().inertia.set(impulseX, impulseY);
        world.add(bubble);
    }
}
