package com.aramirezochoa.nyamnyam.screen.game.run.runtime.prop;

import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Actor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.ActorComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Renderer;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasRegion;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.Array;

import static com.aramirezochoa.nyamnyam.Constant.WORLD_PIXELS_PER_METER;

/** Loops the flame at native scale, centered on the cell and aligned with its base. */
final class FireRenderer implements ActorComponent, Renderer {
    private static final float FRAME_SECONDS = 0.12f;
    private final FireComponent fire;
    private final AtlasRegion ashes;
    private final Array<AtlasRegion> frames;
    private float elapsed;

    FireRenderer(FireComponent fire, TextureAtlas atlas) {
        this.fire = fire;
        ashes = atlas.findRegion("FIRE_ASHES");
        frames = atlas.findRegions("FIRE_FLAME");
        if (ashes == null || frames.isEmpty()) throw new IllegalStateException("Missing fire artwork");
    }

    @Override public void update(float deltaTime, Actor actor) {
        elapsed = (elapsed + deltaTime) % (frames.size * FRAME_SECONDS);
    }

    @Override public void render(Actor actor, SpriteBatch batch) {
        AtlasRegion frame = fire.isLit() ? frames.get((int) (elapsed / FRAME_SECONDS)) : ashes;
        Rectangle bounds = actor.getCollision().bounds;
        float width = frame.getRegionWidth() / (float) WORLD_PIXELS_PER_METER;
        float height = frame.getRegionHeight() / (float) WORLD_PIXELS_PER_METER;
        batch.draw(frame, bounds.x + (bounds.width - width) / 2, bounds.y, width, height);
    }
}
