package com.aramirezochoa.nyamnyam.screen.game.run.runtime.prop;

import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Actor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.ActorComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Renderer;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Transform;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasRegion;
import com.badlogic.gdx.utils.Array;

/** Plays the non-colliding debris frames once, starting after the intact frame. */
final class BreakVisual implements ActorComponent, Renderer {
    private static final float FRAME_SECONDS = 0.09f;
    private final Array<AtlasRegion> frames;
    private float elapsed;

    BreakVisual(Array<AtlasRegion> frames) { this.frames = frames; }

    @Override public void update(float deltaTime, Actor actor) {
        elapsed += deltaTime;
        if (elapsed >= (frames.size - 1) * FRAME_SECONDS) actor.getLifecycle().requestRemoval();
    }

    @Override public void render(Actor actor, SpriteBatch batch) {
        int frame = Math.min(1 + (int) (elapsed / FRAME_SECONDS), frames.size - 1);
        Transform body = actor.getTransform();
        batch.draw(frames.get(frame), body.position.x, body.position.y, body.size.x, body.size.y);
    }
}
