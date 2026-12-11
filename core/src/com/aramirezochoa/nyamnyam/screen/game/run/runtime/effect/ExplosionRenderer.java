package com.aramirezochoa.nyamnyam.screen.game.run.runtime.effect;

import com.aramirezochoa.nyamnyam.media.MediaManager;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Actor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Renderer;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Transform;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasRegion;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.utils.Array;

/** Draws an explosion using its normalized lifetime and the game atlas. */
final class ExplosionRenderer implements Renderer {
    private Array<AtlasRegion> frames;

    @Override public void render(Actor actor, SpriteBatch batch) {
        if (frames == null) {
            TextureAtlas atlas = MediaManager.GAME.get("data/game/game.atlas");
            frames = atlas.findRegions("EXPLODE");
        }
        if (frames.isEmpty()) return;
        float progress = actor.getComponent(Explosion.class).getProgress();
        int frame = Math.min((int) (progress * frames.size), frames.size - 1);
        Transform body = actor.getTransform();
        batch.draw(frames.get(frame), body.position.x, body.position.y, body.size.x, body.size.y);
    }
}
