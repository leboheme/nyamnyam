package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.Array;

/** A stationary explosion that applies its impact on spawn and lives for its animation. */
public final class RuntimeExplosion implements RuntimeComponent, RuntimeRenderer {
    private final Animation<TextureRegion> animation;
    private final float duration;
    private float elapsed;

    private RuntimeExplosion(float duration, Array<? extends TextureRegion> frames) {
        this.duration = duration;
        animation = frames == null || frames.isEmpty() ? null : new Animation<>(duration / frames.size, frames);
    }

    /** Spawns one blast and resolves it immediately, while its source is still active. */
    public static void detonate(RuntimeActor source, float x, float y, float radius, int damageHalves,
                                float duration, Array<? extends TextureRegion> frames) {
        RuntimeActor actor = new RuntimeActor();
        actor.getTransform().set(x - radius, y - radius, radius * 2, radius * 2);
        actor.getCollision().active = false;
        actor.setRenderer(actor.addComponent(new RuntimeExplosion(duration, frames)));
        RuntimeExecutionContext.currentWorld().add(actor);
        RuntimeExecutionContext.currentCombat().resolveExplosion(source, x, y, radius, damageHalves);
    }

    @Override public void update(float deltaTime, RuntimeActor actor) {
        elapsed += deltaTime;
        if (elapsed >= duration) actor.getLifecycle().requestRemoval();
    }

    @Override public void render(RuntimeActor actor, SpriteBatch batch) {
        if (animation == null) return;
        RuntimeTransform body = actor.getTransform();
        batch.draw(animation.getKeyFrame(elapsed), body.position.x, body.position.y, body.size.x, body.size.y);
    }
}
