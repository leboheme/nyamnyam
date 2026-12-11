package com.aramirezochoa.nyamnyam.screen.game.run.creatures;

import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Actor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.CombatComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Renderer;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.CREATURE_DAMAGE_BLINK_SECONDS;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.CREATURE_HURT_SECONDS;

/** Applies shared creature effects around a species-specific sprite renderer. */
final class CreaturePresentationRenderer implements Renderer {
    @FunctionalInterface
    interface Sprite {
        void render(Actor actor, SpriteBatch batch, float offsetX);
    }

    private final Sprite sprite;
    private final Color baseTint;

    CreaturePresentationRenderer(Sprite sprite) {
        this(sprite, null);
    }

    CreaturePresentationRenderer(Sprite sprite, Color baseTint) {
        this.sprite = sprite;
        this.baseTint = baseTint;
    }

    @Override public void render(Actor actor, SpriteBatch batch) {
        CombatComponent combat = actor.getComponent(CombatComponent.class);
        CreatureComponent creature = actor.getComponent(CreatureComponent.class);
        float elapsed = combat.getSecondsSinceDamage();
        boolean flash = elapsed < CREATURE_HURT_SECONDS
                && ((int) (elapsed / CREATURE_DAMAGE_BLINK_SECONDS) & 1) == 0;
        float previousColor = batch.getPackedColor();
        try {
            if (flash) batch.setColor(1f, 0.9f, 0.4f, 1f);
            else if (creature != null && creature.getMood() == CreatureComponent.Mood.ANGRY) {
                batch.setColor(1f, 0.45f, 0.75f, 1f);
            }
            else if (baseTint != null) batch.setColor(baseTint);
            sprite.render(actor, batch, damageOffsetX(elapsed));
        } finally {
            batch.setPackedColor(previousColor);
        }
    }

    private float damageOffsetX(float elapsed) {
        float progress = elapsed / CREATURE_HURT_SECONDS;
        if (progress >= 1) return 0;
        return MathUtils.sin(progress * MathUtils.PI2 * 2f) * (1f - progress) * 0.04f;
    }
}
