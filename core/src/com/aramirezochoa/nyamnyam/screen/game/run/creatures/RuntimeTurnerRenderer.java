package com.aramirezochoa.nyamnyam.screen.game.run.creatures;

import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeActor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeRenderer;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeTransform;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;

/** Shows the bite warning by shaking the sprite while the collision box stays still. */
final class RuntimeTurnerRenderer implements RuntimeRenderer {
    private final TextureRegion region;
    private final RuntimeTurnerController controller;

    RuntimeTurnerRenderer(TextureRegion region, RuntimeTurnerController controller) {
        this.region = region;
        this.controller = controller;
    }

    @Override public void render(RuntimeActor actor, SpriteBatch batch) {
        RuntimeTransform transform = actor.getTransform();
        batch.draw(region, transform.position.x + controller.shakeOffset(), transform.position.y,
                transform.size.x / 2, transform.size.y / 2, transform.size.x, transform.size.y,
                1, 1, transform.rotation);
    }
}
