package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.CREATURE_HURT_SECONDS;
import com.badlogic.gdx.graphics.g2d.TextureRegion;

/** Simple runtime presentation that draws one region using the actor transform. */
public final class RuntimeSpriteRenderer implements RuntimeRenderer {
    private final TextureRegion region;

    public RuntimeSpriteRenderer(TextureRegion region) {
        this.region = region;
    }

    @Override public void render(RuntimeActor actor, SpriteBatch batch) {
        RuntimeTransform transform = actor.getTransform();
        batch.draw(region, transform.position.x + damageOffsetX(actor), transform.position.y,
                transform.size.x / 2, transform.size.y / 2,
                transform.size.x, transform.size.y,
                1, 1, transform.rotation);
    }
    public static float damageOffsetX(RuntimeActor actor) {
        RuntimeCombatComponent combat = actor.getComponent(RuntimeCombatComponent.class);
        if (combat == null) return 0;
        float progress = combat.getSecondsSinceDamage() / CREATURE_HURT_SECONDS;
        if (progress >= 1) return 0;
        return MathUtils.sin(progress * MathUtils.PI2 * 2f) * (1f - progress) * 0.04f;
    }
}
