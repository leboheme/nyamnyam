package com.aramirezochoa.nyamnyam.screen.game.run.runtime.projectile;

import com.aramirezochoa.nyamnyam.Constant;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.ShotDirection;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Actor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Renderer;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Transform;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.Array;

/** Draws the directional shot and its impact centred on the logical body. */
public final class BeamRenderer implements Renderer {
    private final Array<TextureAtlas.AtlasRegion> flying;
    private final Array<TextureAtlas.AtlasRegion> exploding;
    private final ShotDirection direction;
    private boolean visible = true;
    private boolean explosion;
    private float elapsed;

    public BeamRenderer(TextureAtlas atlas, ShotDirection direction) {
        this.direction = direction;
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
        float width = frame.getRegionWidth() / (float) Constant.WORLD_PIXELS_PER_METER
                * transform.size.x / Constant.BEAM_DIMENSION.x;
        float height = frame.getRegionHeight() / (float) Constant.WORLD_PIXELS_PER_METER
                * transform.size.y / Constant.BEAM_DIMENSION.y;
        float left = transform.position.x + (transform.size.x - width) / 2f;
        float bottom = transform.position.y + (transform.size.y - height) / 2f;
        if (direction == ShotDirection.LEFT) {
            batch.draw(frame, left + width, bottom, -width, height);
        } else {
            float angle = (float) Math.toDegrees(Math.atan2(direction.y, direction.x));
            batch.draw(frame, left, bottom, width / 2f, height / 2f, width, height, 1, 1, angle);
        }
    }
}
