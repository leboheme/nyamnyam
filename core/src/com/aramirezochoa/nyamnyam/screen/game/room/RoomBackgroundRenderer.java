package com.aramirezochoa.nyamnyam.screen.game.room;

import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.graphics.g2d.TextureRegion;

import static com.aramirezochoa.nyamnyam.Constant.WORLD_PIXELS_PER_METER;

/** Projects a continuous prototype landscape behind the park's fixed one-meter display grid. */
public final class RoomBackgroundRenderer {
    private static final int PANEL_PIXELS = 64;
    private static final float PANEL_METERS = PANEL_PIXELS / (float) WORLD_PIXELS_PER_METER;
    private final TextureRegion landscape;
    private final TextureRegion sky;
    private final TextureRegion[][] glass = new TextureRegion[2][2];

    public RoomBackgroundRenderer(TextureAtlas atlas) {
        landscape = required(atlas, "ENV_LANDSCAPE");
        sky = new TextureRegion(landscape, 0, 0, 1, 1);
        TextureRegion mask = required(atlas, "ENV_DISPLAY_GLASS");
        if (mask.getRegionWidth() != PANEL_PIXELS || mask.getRegionHeight() != PANEL_PIXELS) {
            throw new IllegalArgumentException("Display mask must be 64x64 pixels");
        }
        // Partial regions preserve the grid for older debug rooms with an odd number of half-meter cells.
        for (int height = 0; height < 2; height++) {
            for (int width = 0; width < 2; width++) {
                int pixelsWide = (width + 1) * PANEL_PIXELS / 2;
                int pixelsHigh = (height + 1) * PANEL_PIXELS / 2;
                glass[height][width] = new TextureRegion(mask, 0, PANEL_PIXELS - pixelsHigh, pixelsWide, pixelsHigh);
            }
        }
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
        for (int row = 0; row < room.getHeight(); row += 2) {
            for (int col = 0; col < room.getWidth(); col += 2) {
                int rows = Math.min(2, room.getHeight() - row);
                int cols = Math.min(2, room.getWidth() - col);
                batch.draw(glass[rows - 1][cols - 1], tile + col * tile, tile + row * tile,
                        Math.min(PANEL_METERS, cols * tile), Math.min(PANEL_METERS, rows * tile));
            }
        }
    }
}
