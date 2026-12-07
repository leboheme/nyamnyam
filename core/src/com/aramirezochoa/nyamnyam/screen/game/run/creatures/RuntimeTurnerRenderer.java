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
        float shake = actor.getComponent(RuntimeFSMCreatureController.class).is(CreatureAction.BITE_WARNING)
                ? controller.shakeOffset() : 0;
        batch.draw(region, transform.position.x + shake, transform.position.y,
                transform.size.x / 2, transform.size.y / 2, transform.size.x, transform.size.y,
                1, 1, transform.rotation);
    }
}
