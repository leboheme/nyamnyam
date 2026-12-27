package com.aramirezochoa.nyamnyam.screen.game.run;

import com.badlogic.gdx.graphics.g2d.TextureAtlas;

/** Theme overrides are selected as a group so a partial set cannot mix two styles. */
public record EnvironmentTheme(TextureAtlas primary, TextureAtlas park) {
    public static final String DEFAULT_ATLAS = "data/game/themes/park.atlas";

    public TextureAtlas atlasFor(String prefix) {
        for (TextureAtlas.AtlasRegion region : primary.getRegions()) {
            if (region.name.startsWith(prefix)) return primary;
        }
        return park;
    }
}
