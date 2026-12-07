package com.aramirezochoa.nyamnyam.screen.game.run.creatures;

import com.aramirezochoa.nyamnyam.screen.game.run.actor.DirectionType;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeActor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeRenderer;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeTransform;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;

/** Draws the shared Walker sprite with a facing chevron and a variant symbol. */
final class RuntimeWalkerRenderer implements RuntimeRenderer {
    private static final String[] V = {"#...#", "#...#", ".#.#.", ".#.#.", "..#.."};
    private static final String[] X = {"#...#", ".#.#.", "..#..", ".#.#.", "#...#"};
    private static final String[] WARNING = {"#", "#", "#", ".", "#"};

    private final TextureRegion sprite;
    private final TextureRegion pixel;
    private final WalkerBrain controller;
    private final String[] symbol;

    RuntimeWalkerRenderer(TextureRegion region, WalkerBrain controller, CreatureType type) {
        sprite = region;
        pixel = new TextureRegion(region, region.getRegionWidth() / 2, region.getRegionHeight() / 2, 1, 1);
        this.controller = controller;
        symbol = switch (type) {
            case WALKER_B -> V;
            case WALKER_X -> X;
            default -> null;
        };
    }

    @Override public void render(RuntimeActor actor, SpriteBatch batch) {
        RuntimeTransform body = actor.getTransform();
        float center = body.position.x + body.size.x / 2;
        float y = body.position.y;
        batch.draw(sprite, body.position.x, y, body.size.x, body.size.y);

        float labelY = y + body.size.y + 2;
        if (symbol != null) drawSymbol(batch, symbol, center, labelY);
        if (actor.getComponent(RuntimeFSMCreatureController.class).is(CreatureAction.BURST_DELAY)) {
            drawSymbol(batch, WARNING, center + 8, labelY);
        }

        float color = batch.getPackedColor();
        batch.setColor(0, 0, 0, 1);
        boolean right = controller.getFacing() == DirectionType.RIGHT;
        float tip = center + (right ? 3 : -5);
        float back = tip + (right ? -2 : 2);
        batch.draw(pixel, tip, y + 7, 2, 2);
        batch.draw(pixel, back, y + 5, 2, 2);
        batch.draw(pixel, back, y + 9, 2, 2);
        batch.setPackedColor(color);
    }

    private void drawSymbol(SpriteBatch batch, String[] glyph, float center, float bottom) {
        float left = center - glyph[0].length();
        for (int row = 0; row < glyph.length; row++) {
            for (int col = 0; col < glyph[row].length(); col++) {
                if (glyph[row].charAt(col) == '#') {
                    batch.draw(pixel, left + 2 * col, bottom + 2 * (glyph.length - 1 - row), 2, 2);
                }
            }
        }
    }
}
