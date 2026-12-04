package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.aramirezochoa.nyamnyam.Constant;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.Array;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.BUBBLE_COLD_SECONDS;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.BUBBLE_WARM_SECONDS;

/** Presents an actor-runtime empty bubble using the existing air animations. */
public final class RuntimeBubbleRenderer implements RuntimeRenderer {
    private final Array<TextureAtlas.AtlasRegion> cold;
    private final Array<TextureAtlas.AtlasRegion> warm;
    private final Array<TextureAtlas.AtlasRegion> hot;
    private final Array<TextureAtlas.AtlasRegion> explode;

    public RuntimeBubbleRenderer(TextureAtlas atlas) {
        cold = regions(atlas, "AIR_RAISE_COLD");
        warm = regions(atlas, "AIR_RAISE_WARM");
        hot = regions(atlas, "AIR_RAISE_HOT");
        explode = regions(atlas, "EXPLODE");
    }

    @Override public void render(RuntimeActor actor, SpriteBatch batch) {
        RuntimeBubbleComponent bubble = actor.getComponent(RuntimeBubbleComponent.class);
        Array<TextureAtlas.AtlasRegion> frames = bubble.isBursting()
                ? explode : frames(bubble.getElapsedLifetime());
        float elapsed = bubble.isBursting() ? bubble.getBurstElapsed() : bubble.getElapsedLifetime();
        int index = bubble.isBursting()
                ? Math.min(frames.size - 1, (int) (elapsed / Constant.EXPLODE_TIME * frames.size))
                : (int) (elapsed / Constant.EXPLODE_TIME) % frames.size;
        TextureRegion frame = frames.get(index);
        RuntimeTransform transform = actor.getTransform();
        float width = frame.getRegionWidth();
        float height = frame.getRegionHeight();
        batch.draw(frame, transform.position.x + (transform.size.x - width) / 2,
                transform.position.y + (transform.size.y - height) / 2, width, height);
    }

    private Array<TextureAtlas.AtlasRegion> frames(float elapsed) {
        if (elapsed < BUBBLE_COLD_SECONDS) return cold;
        if (elapsed < BUBBLE_COLD_SECONDS + BUBBLE_WARM_SECONDS) return warm;
        return hot;
    }

    private Array<TextureAtlas.AtlasRegion> regions(TextureAtlas atlas, String name) {
        Array<TextureAtlas.AtlasRegion> result = atlas.findRegions(name);
        if (result.size == 0) throw new IllegalStateException("Missing bubble animation: " + name);
        return result;
    }
}
