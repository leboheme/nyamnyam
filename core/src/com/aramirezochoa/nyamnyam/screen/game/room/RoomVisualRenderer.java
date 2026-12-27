package com.aramirezochoa.nyamnyam.screen.game.room;

import static com.aramirezochoa.nyamnyam.Constant.WORLD_TILE_PIXELS;
import static com.aramirezochoa.nyamnyam.Constant.WORLD_PIXELS_PER_METER;

import com.aramirezochoa.nyamnyam.media.MediaManager;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;

/** Draws the exact terrain and decoration selected in Tiled. */
final class RoomVisualRenderer {
    private final RoomVisualConfig visual;
    private final TextureRegion[] palette;
    private final Texture background;

    RoomVisualRenderer(RoomVisualConfig visual, MediaManager media) {
        this.visual = visual;
        if (visual.backgroundKey != null) {
            background = media.getBackground(visual.backgroundKey);
        } else {
            background = visual.background < 0 ? null : media.get(visual.images[visual.background]);
        }
        palette = new TextureRegion[visual.palette.length];
        for (int i = 0; i < palette.length; i++) {
            RoomVisualConfig.Tile tile = visual.palette[i];
            Texture texture = media.get(visual.images[tile.image]);
            if (tile.x + WORLD_TILE_PIXELS > texture.getWidth() || tile.y + WORLD_TILE_PIXELS > texture.getHeight())
                throw new IllegalArgumentException("Visual tile exceeds its texture");
            palette[i] = new TextureRegion(texture, tile.x, tile.y, WORLD_TILE_PIXELS, WORLD_TILE_PIXELS);
        }
    }

    void render(RoomInstance room, SpriteBatch batch) {
        if (background != null) {
            float tile = room.getTileSize();
            if (background.getWidth() != room.getWidth() * WORLD_TILE_PIXELS
                    || background.getHeight() != room.getHeight() * WORLD_TILE_PIXELS)
                throw new IllegalArgumentException("Background texture must match room dimensions");
            batch.draw(background, tile, tile, background.getWidth() / (float) WORLD_PIXELS_PER_METER,
                    background.getHeight() / (float) WORLD_PIXELS_PER_METER);
        }
        for (int[][] layer : visual.bgProps) renderLayer(room, batch, layer);
    }

    void renderForeground(RoomInstance room, SpriteBatch batch) {
        for (int[][] layer : visual.fgProps) renderLayer(room, batch, layer);
    }

    private void renderLayer(RoomInstance room, SpriteBatch batch, int[][] cells) {
        float tile = room.getTileSize();
        for (int row = 0; row < room.getHeight(); row++) {
            for (int col = 0; col < room.getWidth(); col++) {
                int cell = cells[row][col];
                if (cell != 0) batch.draw(palette[cell - 1], (col + 1) * tile,
                        (room.getHeight() - row) * tile, tile, tile);
            }
        }
    }
}
