package com.aramirezochoa.nyamnyam.screen.game.run.creatures;

import com.aramirezochoa.nyamnyam.screen.game.run.actor.DirectionType;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeActor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeCombatComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeRenderer;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeTransform;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.*;

/** Shakes the sprite as a warning before a stampede. */
final class RuntimeBigWalkerRenderer implements RuntimeRenderer {
    private final TextureRegion sprite;
    private final RuntimeBigWalkerController controller;

    RuntimeBigWalkerRenderer(TextureRegion sprite, RuntimeBigWalkerController controller) {
        this.sprite = sprite;
        this.controller = controller;
    }

    @Override public void render(RuntimeActor actor, SpriteBatch batch) {
        RuntimeTransform transform = actor.getTransform();
        float shake = 0;
        if (controller.isPreparingStampede()) {
            float elapsed = actor.getComponent(RuntimeCombatComponent.class).getSecondsSinceDamage();
            shake = MathUtils.sin(MathUtils.PI2 * elapsed / BIG_WALKER_SHAKE_PERIOD_SECONDS) * BIG_WALKER_SHAKE_AMPLITUDE;
        }
        DirectionType facing = actor.getIntentComponent().getIntent().facing;
        batch.draw(sprite, transform.position.x + shake, transform.position.y,
                transform.size.x / 2, transform.size.y / 2, transform.size.x, transform.size.y,
                facing == DirectionType.RIGHT ? 1 : -1, 1, transform.rotation);
    }
}
