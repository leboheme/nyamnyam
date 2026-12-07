package com.aramirezochoa.nyamnyam.screen.game.room.terrain;

import com.aramirezochoa.nyamnyam.screen.game.room.CollisionWorld;
import com.aramirezochoa.nyamnyam.screen.game.room.TerrainQueries;

import java.util.ArrayList;
import java.util.List;

/** Static walking spans sampled at tile centers for vertical segments of different heights. */
public final class RoomPlatformMap {
    private static final float SUPPORT_TOLERANCE = 0.05f;

    public enum Profile {
        HEIGHT_16(16), HEIGHT_32(32), HEIGHT_48(48);

        public final int height;

        Profile(int height) {
            this.height = height;
        }
    }

    public enum End {
        WALL, EDGE
    }

    /** Gap widths are in world pixels, or -1 when there is no clear gap to another span. */
    public record Span(float left, float right, float footY, End leftEnd, End rightEnd,
                       int leftGapWidth, int rightGapWidth) { }

    private record Layer(Span[][] bySupport, List<Span> spans) { }

    private final int tile;
    private final int columns;
    private final int rows;
    private final Layer[] layers = new Layer[Profile.values().length];

    public RoomPlatformMap(CollisionWorld terrain) {
        tile = terrain.getTileSize();
        columns = (int) (terrain.getWidth() / tile);
        rows = (int) (terrain.getHeight() / tile);
        int[][] clearance = new int[rows][columns];
        boolean[][] supported = new boolean[rows][columns];

        for (int row = rows - 1; row >= 0; row--) {
            for (int col = 0; col < columns; col++) {
                float centerX = (col + 0.5f) * tile;
                float footY = row * tile;
                if (!terrain.containsBounds(centerX, footY, 1f, tile)
                        || terrain.getTileType(col, row).blocksFromBelow()) continue;
                clearance[row][col] = tile + (row + 1 < rows ? clearance[row + 1][col] : 0);
                supported[row][col] = TerrainQueries.hasSupportAt(terrain, centerX, footY);
            }
        }

        for (Profile profile : Profile.values()) {
            layers[profile.ordinal()] = buildLayer(profile.height, clearance, supported);
        }
    }

    /** Finds the span for explicit world-space feet coordinates, or null without a valid support. */
    public Span spanAt(Profile profile, float x, float footY) {
        int col = (int) Math.floor(x / tile);
        int row = Math.round(footY / tile);
        if (row < 0 || row >= rows || col < 0 || col >= columns
                || Math.abs(footY - row * tile) > SUPPORT_TOLERANCE) return null;
        return layers[profile.ordinal()].bySupport()[row][col];
    }

    public List<Span> spans(Profile profile) {
        return layers[profile.ordinal()].spans();
    }

    private Layer buildLayer(int height, int[][] clearance, boolean[][] supported) {
        Span[][] bySupport = new Span[rows][columns];
        List<Span> spans = new ArrayList<>();
        for (int row = 0; row < rows; row++) {
            int col = 0;
            while (col < columns) {
                if (!supported[row][col] || clearance[row][col] < height) {
                    col++;
                    continue;
                }
                int first = col;
                do {
                    col++;
                } while (col < columns && supported[row][col] && clearance[row][col] >= height);
                Span span = new Span(first * tile, col * tile, row * tile,
                        endAt(clearance[row], first - 1, height), endAt(clearance[row], col, height),
                        gapWidth(clearance[row], supported[row], first - 1, -1, height),
                        gapWidth(clearance[row], supported[row], col, 1, height));
                spans.add(span);
                for (int covered = first; covered < col; covered++) {
                    bySupport[row][covered] = span;
                }
            }
        }
        return new Layer(bySupport, List.copyOf(spans));
    }

    private End endAt(int[] clearance, int column, int height) {
        return column < 0 || column >= columns || clearance[column] < height ? End.WALL : End.EDGE;
    }

    private int gapWidth(int[] clearance, boolean[] supported, int start, int direction, int height) {
        for (int col = start; endAt(clearance, col, height) == End.EDGE; col += direction) {
            if (supported[col]) return Math.abs(col - start) * tile;
        }
        return -1;
    }
}
