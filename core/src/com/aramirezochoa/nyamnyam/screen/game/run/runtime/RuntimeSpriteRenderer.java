package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;

/** Simple runtime presentation that draws one region using the actor transform. */
public final class RuntimeSpriteRenderer implements RuntimeRenderer {
    private final TextureRegion region;

    public RuntimeSpriteRenderer(TextureRegion region) {
        this.region = region;
    }

    @Override public void render(RuntimeActor actor, SpriteBatch batch) {
        render(actor, batch, 0);
    }

    public void render(RuntimeActor actor, SpriteBatch batch, float offsetX) {
        RuntimeTransform transform = actor.getTransform();
        batch.draw(region, transform.position.x + offsetX, transform.position.y,
                transform.size.x / 2, transform.size.y / 2,
                transform.size.x, transform.size.y,
                1, 1, transform.rotation);
    }
}
