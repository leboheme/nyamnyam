package com.aramirezochoa.nyamnyam.screen.game.run.creatures;

import static com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeSpriteRenderer.damageOffsetX;

import com.aramirezochoa.nyamnyam.screen.game.run.actor.DirectionType;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeActor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeRenderer;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeTransform;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;

/** Draws a provisional creature sprite with a facing chevron and an optional symbol. */
final class RuntimeWalkerRenderer implements RuntimeRenderer {
    private static final String[] V = {"#...#", "#...#", ".#.#.", ".#.#.", "..#.."};
    private static final String[] X = {"#...#", ".#.#.", "..#..", ".#.#.", "#...#"};
    private static final String[] H = {"#...#", "#...#", "#####", "#...#", "#...#"};

    private final TextureRegion sprite;
    private final TextureRegion pixel;
    private final String[] symbol;

    RuntimeWalkerRenderer(TextureRegion region, CreatureType type) {
        sprite = region;
        pixel = new TextureRegion(region, region.getRegionWidth() / 2, region.getRegionHeight() / 2, 1, 1);
        symbol = switch (type) {
            case WALKER_B -> V;
            case WALKER_X -> X;
            case HOPPER -> H;
            default -> null;
        };
    }

    @Override public void render(RuntimeActor actor, SpriteBatch batch) {
        RuntimeTransform body = actor.getTransform();
        float x = body.position.x + damageOffsetX(actor);
        float center = x + body.size.x / 2;
        float y = body.position.y;
        batch.draw(sprite, x, y, body.size.x, body.size.y);

        float labelY = y + body.size.y + 0.0625f;
        if (symbol != null) drawSymbol(batch, symbol, center, labelY);

        float color = batch.getPackedColor();
        batch.setColor(0, 0, 0, 1);
        boolean right = actor.getIntentComponent().getIntent().facing == DirectionType.RIGHT;
        float tip = center + (right ? 0.09375f : -0.15625f);
        float back = tip + (right ? -0.0625f : 0.0625f);
        float chevronY = y + body.size.y / 2 - 0.03125f;
        batch.draw(pixel, tip, chevronY, 0.0625f, 0.0625f);
        batch.draw(pixel, back, chevronY - 0.0625f, 0.0625f, 0.0625f);
        batch.draw(pixel, back, chevronY + 0.0625f, 0.0625f, 0.0625f);
        batch.setPackedColor(color);
    }

    private void drawSymbol(SpriteBatch batch, String[] glyph, float center, float bottom) {
        float left = center - 0.03125f * glyph[0].length();
        for (int row = 0; row < glyph.length; row++) {
            for (int col = 0; col < glyph[row].length(); col++) {
                if (glyph[row].charAt(col) == '#') {
                    batch.draw(pixel, left + 0.0625f * col, bottom + 0.0625f * (glyph.length - 1 - row), 0.0625f, 0.0625f);
                }
            }
        }
    }
}
