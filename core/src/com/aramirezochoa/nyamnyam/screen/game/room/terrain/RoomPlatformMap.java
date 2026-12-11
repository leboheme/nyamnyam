package com.aramirezochoa.nyamnyam.screen.game.room.terrain;

import com.aramirezochoa.nyamnyam.screen.game.room.CollisionWorld;
import com.aramirezochoa.nyamnyam.screen.game.room.TerrainQueries;
import com.aramirezochoa.nyamnyam.screen.game.room.TileType;

import java.util.ArrayList;
import java.util.List;

import static com.aramirezochoa.nyamnyam.Constant.SUPPORT_HEIGHT_TOLERANCE;

/** Static walking spans and upward platform projections for different body heights. */
public final class RoomPlatformMap {

    public enum Profile {
        HEIGHT_HALF(0.5f), HEIGHT_1(1), HEIGHT_2(2), HEIGHT_3(3);

        public final float height;

        Profile(float height) {
            this.height = height;
        }
    }

    public enum End {
        WALL, EDGE
    }

    /** Gap widths are in tiles, or -1 when there is no clear gap to another span. */
    public record Span(float left, float right, float footY, End leftEnd, End rightEnd,
                       int leftGapWidth, int rightGapWidth) { }

    /** Horizontal interval on a lower span with a directly projected one-way platform above it. */
    public record VerticalLink(float left, float right, Span lower, Span upper) {
        public float height() { return upper.footY() - lower.footY(); }
    }

    private record Layer(Span[][] bySupport, List<Span> spans, List<VerticalLink> links) { }

    private final int tile;
    private final int columns;
    private final int rows;
    private final Layer[] layers = new Layer[Profile.values().length];

    public RoomPlatformMap(CollisionWorld terrain) {
        tile = terrain.getTileSize();
        columns = (int) (terrain.getWidth() / tile);
        rows = (int) (terrain.getHeight() / tile);
        float[][] clearance = new float[rows][columns];
        boolean[][] supported = new boolean[rows][columns];

        for (int row = rows - 1; row >= 0; row--) {
            for (int col = 0; col < columns; col++) {
                float centerX = (col + 0.5f) * tile;
                float footY = row * tile;
                TileType type = terrain.getTileType(col, row);
                if (!terrain.containsBounds(centerX, footY, 0.0625f, tile) || type == TileType.SOLID) continue;
                clearance[row][col] = type == TileType.UPPER_HALF ? tile / 2f : tile;
                if (type != TileType.UPPER_HALF && type != TileType.SLAB) {
                    clearance[row][col] = tile + (row + 1 < rows ? clearance[row + 1][col] : 0);
                }
                supported[row][col] = TerrainQueries.hasSupportAt(terrain, centerX, footY);
            }
        }

        int[][] platformAbove = projectPlatforms(terrain, clearance, supported);
        for (Profile profile : Profile.values()) {
            layers[profile.ordinal()] = buildLayer(profile.height, clearance, supported, platformAbove);
        }
    }

    /** Finds the span for explicit world-space feet coordinates, or null without a valid support. */
    public Span spanAt(Profile profile, float x, float footY) {
        int col = (int) Math.floor(x / tile);
        int row = Math.round(footY / tile);
        if (row < 0 || row >= rows || col < 0 || col >= columns
                || Math.abs(footY - row * tile) > SUPPORT_HEIGHT_TOLERANCE) return null;
        return layers[profile.ordinal()].bySupport()[row][col];
    }

    public List<Span> spans(Profile profile) {
        return layers[profile.ordinal()].spans();
    }

    public List<VerticalLink> verticalLinks(Profile profile) {
        return layers[profile.ordinal()].links();
    }

    private int[][] projectPlatforms(CollisionWorld terrain, float[][] clearance, boolean[][] supported) {
        int[][] platformAbove = new int[rows][columns];
        for (int col = 0; col < columns; col++) {
            int platform = 0;
            for (int row = rows - 1; row >= 0; row--) {
                if (clearance[row][col] == 0 || terrain.getTileType(col, row) == TileType.SLAB
                        || terrain.getTileType(col, row) == TileType.UPPER_HALF) {
                    platform = 0;
                } else if (supported[row][col]) {
                    platformAbove[row][col] = platform;
                    platform = row > 0 && terrain.getTileType(col, row - 1) == TileType.PLATFORM ? row : 0;
                }
            }
        }
        return platformAbove;
    }

    private Layer buildLayer(float height, float[][] clearance, boolean[][] supported, int[][] platformAbove) {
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
        return new Layer(bySupport, List.copyOf(spans), buildVerticalLinks(bySupport, platformAbove));
    }

    private List<VerticalLink> buildVerticalLinks(Span[][] bySupport, int[][] platformAbove) {
        List<VerticalLink> links = new ArrayList<>();
        for (int row = 0; row < rows; row++) {
            int col = 0;
            while (col < columns) {
                int targetRow = platformAbove[row][col];
                Span lower = bySupport[row][col];
                Span upper = targetRow == 0 ? null : bySupport[targetRow][col];
                if (lower == null || upper == null) {
                    col++;
                    continue;
                }

                int first = col;
                do {
                    col++;
                } while (col < columns && bySupport[row][col] == lower
                        && platformAbove[row][col] == targetRow && bySupport[targetRow][col] == upper);
                links.add(new VerticalLink(first * tile, col * tile, lower, upper));
            }
        }
        return List.copyOf(links);
    }

    private End endAt(float[] clearance, int column, float height) {
        return column < 0 || column >= columns || clearance[column] < height ? End.WALL : End.EDGE;
    }

    private int gapWidth(float[] clearance, boolean[] supported, int start, int direction, float height) {
        for (int col = start; endAt(clearance, col, height) == End.EDGE; col += direction) {
            if (supported[col]) return Math.abs(col - start) * tile;
        }
        return -1;
    }
}
