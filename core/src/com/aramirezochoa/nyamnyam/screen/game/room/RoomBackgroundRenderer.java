package com.aramirezochoa.nyamnyam.screen.game.room;

import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.graphics.g2d.TextureRegion;

import static com.aramirezochoa.nyamnyam.Constant.WORLD_PIXELS_PER_METER;

/** Projects the continuous area landscape behind independently authored room art. */
public final class RoomBackgroundRenderer {
    private final TextureRegion landscape;
    private final TextureRegion sky;

    public RoomBackgroundRenderer(TextureAtlas atlas) {
        landscape = required(atlas, "ENV_LANDSCAPE");
        sky = new TextureRegion(landscape, 0, 0, 1, 1);
    }

    private static TextureRegion required(TextureAtlas atlas, String name) {
        TextureRegion region = atlas.findRegion(name, 0);
        if (region == null) throw new IllegalArgumentException("Missing background region: " + name);
        return region;
    }

    /** Keeps landscape pixels at the actor art scale; taller rooms reveal a calm extension of the sky. */
    public void render(RoomInstance room, SpriteBatch batch) {
        float tile = room.getTileSize();
        float width = room.getWidth() * tile, height = room.getHeight() * tile;
        batch.draw(sky, tile, tile, width, height);
        // Crop the panorama to the room instead of stretching it or drawing over the perimeter.
        float visibleWidth = Math.min(width, landscape.getRegionWidth() / (float) WORLD_PIXELS_PER_METER);
        float visibleHeight = Math.min(height, landscape.getRegionHeight() / (float) WORLD_PIXELS_PER_METER);
        float u2 = landscape.getU() + visibleWidth * WORLD_PIXELS_PER_METER
                / landscape.getTexture().getWidth();
        float v = landscape.getV2() - visibleHeight * WORLD_PIXELS_PER_METER
                / landscape.getTexture().getHeight();
        batch.draw(landscape.getTexture(), tile, tile, visibleWidth, visibleHeight,
                landscape.getU(), landscape.getV2(), u2, v);
    }
}
