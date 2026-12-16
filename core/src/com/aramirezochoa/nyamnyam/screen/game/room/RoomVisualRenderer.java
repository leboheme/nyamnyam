package com.aramirezochoa.nyamnyam.screen.game.room;

import static com.aramirezochoa.nyamnyam.Constant.WORLD_TILE_PIXELS;

import com.aramirezochoa.nyamnyam.media.MediaManager;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;

/** Draws the exact terrain and decoration selected in Tiled. */
final class RoomVisualRenderer {
    private final RoomVisualConfig visual;
    private final TextureRegion[] palette;

    RoomVisualRenderer(RoomVisualConfig visual, MediaManager media) {
        this.visual = visual;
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
