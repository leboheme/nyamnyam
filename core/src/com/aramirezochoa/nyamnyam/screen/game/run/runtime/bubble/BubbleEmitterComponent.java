package com.aramirezochoa.nyamnyam.screen.game.run.runtime.bubble;

import com.aramirezochoa.nyamnyam.screen.game.room.CollisionWorld;
import com.aramirezochoa.nyamnyam.screen.game.room.TerrainCollisionProfile;
import com.aramirezochoa.nyamnyam.screen.game.room.TerrainQueries;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Actor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.ActorComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.ActorWorld;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Transform;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.BUBBLE_ATTRACTION_SPEED;

/** The timer and outlet of one authored bubble emitter. */
public final class BubbleEmitterComponent implements ActorComponent {
    private final ActorWorld world;
    private final CollisionWorld terrain;
    private final CollisionWorld clearance;
    private final TextureAtlas atlas;
    private final int dx, dy;
    private final float intervalSeconds;
    private float remaining;

    BubbleEmitterComponent(ActorWorld world, CollisionWorld terrain,
                                 TextureAtlas atlas, int dx, int dy, float intervalSeconds) {
        this.world = world;
        this.terrain = terrain;
        clearance = TerrainCollisionProfile.SOLID_ONLY.view(terrain);
        this.atlas = atlas;
        this.dx = dx;
        this.dy = dy;
        this.intervalSeconds = intervalSeconds;
        remaining = intervalSeconds;
    }

    @Override public void update(float deltaTime, Actor actor) {
        remaining -= deltaTime;
        if (remaining > 0) return;
        remaining = intervalSeconds;

        Transform outlet = actor.getTransform();
        float x = outlet.position.x, y = outlet.position.y;
        if (!TerrainQueries.isAreaClear(clearance, x, y, outlet.size.x, outlet.size.y)) return;
        Actor bubble = BubbleFactory.bubble(x, y, BubbleType.NORMAL,
                atlas, world, terrain);
        float impulseX = dx * BUBBLE_ATTRACTION_SPEED;
        float impulseY = dy * BUBBLE_ATTRACTION_SPEED;
        bubble.getComponent(BubbleMotor.class).getImpulse().set(impulseX, impulseY);
        bubble.getMotion().velocity.set(impulseX, impulseY);
        bubble.getMotion().inertia.set(impulseX, impulseY);
        world.add(bubble);
    }
}
