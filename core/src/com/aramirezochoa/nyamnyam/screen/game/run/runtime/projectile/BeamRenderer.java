package com.aramirezochoa.nyamnyam.screen.game.run.runtime.projectile;

import com.aramirezochoa.nyamnyam.Constant;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Actor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Renderer;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Transform;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.Array;

/** Draws the directional shot and its impact centred on the logical body. */
public final class BeamRenderer implements Renderer {
    private static final float SPRITE_SIZE = 1f;
    private final Array<TextureAtlas.AtlasRegion> flying;
    private final Array<TextureAtlas.AtlasRegion> exploding;
    private final boolean right;
    private boolean visible = true;
    private boolean explosion;
    private float elapsed;

    public BeamRenderer(TextureAtlas atlas, boolean right) {
        this.right = right;
        flying = atlas.findRegions("NYAM_BEAM_FLIGHT");
        exploding = atlas.findRegions("NYAM_BEAM_IMPACT");
        if (flying.size == 0 || exploding.size == 0)
            throw new IllegalStateException("Missing beam or explosion animation");
    }

    public void update(float deltaTime) { elapsed += deltaTime; }
    public void hide() { visible = false; }
    public void explode() { visible = true; explosion = true; elapsed = 0; }

    @Override public void render(Actor actor, SpriteBatch batch) {
        if (!visible) return;
        Array<TextureAtlas.AtlasRegion> frames = explosion ? exploding : flying;
        int index = explosion
                ? Math.min(frames.size - 1, (int) (elapsed / Constant.EXPLODE_TIME * frames.size))
                : (int) (elapsed / Constant.EXPLODE_TIME) % frames.size;
        TextureRegion frame = frames.get(index);
        Transform transform = actor.getTransform();
        float left = transform.position.x + (transform.size.x - SPRITE_SIZE) / 2f;
        batch.draw(frame, right ? left : left + SPRITE_SIZE,
                transform.position.y + (transform.size.y - SPRITE_SIZE) / 2f,
                right ? SPRITE_SIZE : -SPRITE_SIZE, SPRITE_SIZE);
    }
}
