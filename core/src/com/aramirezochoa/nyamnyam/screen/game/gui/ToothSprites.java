package com.aramirezochoa.nyamnyam.screen.game.gui;

import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.graphics.g2d.TextureRegion;

/** Selects the shared tooth artwork for health containers and collectible pieces. */
public final class ToothSprites {
    private final TextureRegion empty;
    private final TextureRegion normalFull;
    private final TextureRegion normalHalf;
    private final TextureRegion cariesFull;
    private final TextureRegion cariesHalf;

    public ToothSprites(TextureAtlas atlas) {
        empty = atlas.findRegion("TEETH_EMPTY");
        normalFull = atlas.findRegion("TEETH_NORMAL_FULL");
        normalHalf = atlas.findRegion("TEETH_NORMAL_HALF");
        cariesFull = atlas.findRegion("TEETH_CARIES_FULL");
        cariesHalf = atlas.findRegion("TEETH_CARIES_HALF");
        if (empty == null || normalFull == null || normalHalf == null
                || cariesFull == null || cariesHalf == null) {
            throw new IllegalArgumentException("Missing tooth sprites in game atlas");
        }
    }

    public TextureRegion get(int halves, boolean caries) {
        if (halves <= 0) return empty;
        if (caries) return halves == 1 ? cariesHalf : cariesFull;
        return halves == 1 ? normalHalf : normalFull;
    }
}
