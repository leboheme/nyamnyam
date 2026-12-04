package com.aramirezochoa.nyamnyam.screen.game.run.creatures;

import com.aramirezochoa.nyamnyam.Constant;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeActor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeRenderer;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeSpriteRenderer;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;

/** Shows the fear warning using the provisional Walker sprite. */
final class RuntimeWalkerRenderer implements RuntimeRenderer {
    private final RuntimeSpriteRenderer sprite;
    private final RuntimeWalkerController controller;

    RuntimeWalkerRenderer(TextureRegion region, RuntimeWalkerController controller) {
        sprite = new RuntimeSpriteRenderer(region);
        this.controller = controller;
    }

    @Override public void render(RuntimeActor actor, SpriteBatch batch) {
        CreatureAction action = controller.getAction();
        if (action != CreatureAction.FATAL_PROXIMITY && action != CreatureAction.BURST_DELAY) {
            sprite.render(actor, batch);
            return;
        }

        float previousColor = batch.getPackedColor();
        batch.setColor(Constant.ENEMY_SCARED_COLOR);
        sprite.render(actor, batch);
        batch.setPackedColor(previousColor);
    }
}
