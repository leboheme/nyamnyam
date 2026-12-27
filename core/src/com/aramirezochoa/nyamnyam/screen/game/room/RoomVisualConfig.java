package com.aramirezochoa.nyamnyam.screen.game.room;

import static com.aramirezochoa.nyamnyam.Constant.WORLD_TILE_PIXELS;

/** Authored visual cells, independent of terrain and collision queries. Zero cells are empty. */
public class RoomVisualConfig {
    public String[] images;
    public String backgroundKey;
    // Older version 5 rooms store a background index in images.
    public int background = -1;
    public Tile[] palette;
    public int[][][] bgProps;
    public int[][][] fgProps;
    public int[][] tiles;
    public int[][] props;

    public static class Tile {
        public int image;
        public int x;
        public int y;
    }

    boolean hasBackground() {
        return backgroundKey != null || background >= 0;
    }

    void validate(int width, int height) {
        if (images == null || palette == null) throw new IllegalArgumentException("Missing room visual palette");
        if (background < -1 || background >= images.length)
            throw new IllegalArgumentException("Invalid room background image index");
        if (backgroundKey != null && (background >= 0 || !backgroundKey.matches("bg_[a-z0-9_]+")))
            throw new IllegalArgumentException("Invalid room background key: " + backgroundKey);
        for (String image : images) {
            if (image == null || !image.startsWith("data/areas/tilesets/") || !image.endsWith(".png")
                    || image.contains("\\") || image.contains("//"))
                throw new IllegalArgumentException("Invalid room visual image path");
            for (String segment : image.split("/")) {
                if (segment.equals(".") || segment.equals(".."))
                    throw new IllegalArgumentException("Invalid room visual image path");
            }
        }
        for (Tile tile : palette) {
            if (tile == null || tile.image < 0 || tile.image >= images.length
                    || tile.x < 0 || tile.y < 0 || tile.x % WORLD_TILE_PIXELS != 0 || tile.y % WORLD_TILE_PIXELS != 0)
                throw new IllegalArgumentException("Invalid room visual tile");
        }
        if (bgProps == null || fgProps == null) {
            throw new IllegalArgumentException("Missing room prop groups");
        }
        for (int[][] layer : bgProps) validateLayer(layer, width, height);
        for (int[][] layer : fgProps) validateLayer(layer, width, height);
    }

    private void validateLayer(int[][] layer, int width, int height) {
        if (layer == null || layer.length != height) throw new IllegalArgumentException("Invalid visual layer height");
        for (int[] row : layer) {
            if (row == null || row.length != width) throw new IllegalArgumentException("Invalid visual layer width");
            for (int cell : row) {
                if (cell < 0 || cell > palette.length) throw new IllegalArgumentException("Invalid visual cell index");
            }
        }
    }
}
