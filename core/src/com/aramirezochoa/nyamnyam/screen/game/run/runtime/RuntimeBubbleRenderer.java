package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.aramirezochoa.nyamnyam.Constant;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.Array;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.BUBBLE_COLD_SECONDS;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.BUBBLE_WARM_SECONDS;

/** Presents an actor-runtime bubble using the existing air animations. */
public final class RuntimeBubbleRenderer implements RuntimeRenderer {
    private static final float SPRITE_SIZE = 1f;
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
        boolean captured = actor.getComponent(RuntimeBubbleCapture.class) != null;
        float width = captured ? transform.size.x : SPRITE_SIZE;
        float height = captured ? transform.size.y : SPRITE_SIZE;
        float x = transform.position.x + (transform.size.x - width) / 2;
        float y = transform.position.y + (transform.size.y - height) / 2;
        batch.draw(frame, x, y, width, height);

        if (captured && !bubble.isBursting()) {
            float diameter = Math.min(width, height) * 0.55f;
            float previousColor = batch.getPackedColor();
            batch.setColor(1f, 0.75f, 0.35f, 1f);
            batch.draw(hot.first(), x + (width - diameter) / 2, y + (height - diameter) / 2,
                    diameter, diameter);
            batch.setPackedColor(previousColor);
        }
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
