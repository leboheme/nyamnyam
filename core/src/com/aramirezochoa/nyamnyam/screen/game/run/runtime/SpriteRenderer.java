package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;

/** Simple runtime presentation that draws one region using the actor transform. */
public final class SpriteRenderer implements Renderer {
    private final TextureRegion region;

    public SpriteRenderer(TextureRegion region) {
        this.region = region;
    }

    @Override public void render(Actor actor, SpriteBatch batch) {
        render(actor, batch, 0);
    }

    public void render(Actor actor, SpriteBatch batch, float offsetX) {
        Transform transform = actor.getTransform();
        batch.draw(region, transform.position.x + offsetX, transform.position.y,
                transform.size.x / 2, transform.size.y / 2,
                transform.size.x, transform.size.y,
                1, 1, transform.rotation);
    }
}
