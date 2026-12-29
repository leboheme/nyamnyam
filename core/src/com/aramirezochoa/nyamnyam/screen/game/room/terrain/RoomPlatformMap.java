package com.aramirezochoa.nyamnyam.screen.game.room.terrain;

import com.aramirezochoa.nyamnyam.screen.game.room.CollisionWorld;
import com.aramirezochoa.nyamnyam.screen.game.room.TerrainQueries;
import com.aramirezochoa.nyamnyam.screen.game.room.TileType;

import java.util.ArrayList;
import java.util.List;

import static com.aramirezochoa.nyamnyam.Constant.SUPPORT_HEIGHT_TOLERANCE;

/** Cached walking spans and upward platform projections for different body heights. */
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

    /** Gap widths are in meters, or -1 when there is no clear gap to another span. */
    public record Span(float left, float right, float footY, End leftEnd, End rightEnd,
                       float leftGapWidth, float rightGapWidth) { }

    /** Horizontal interval on a lower span with a directly projected one-way platform above it. */
    public record VerticalLink(float left, float right, Span lower, Span upper) {
        public float height() { return upper.footY() - lower.footY(); }
    }

    private record Layer(Span[][] bySupport, List<Span> spans, List<VerticalLink> links) { }

    private final CollisionWorld terrain;
    private final float tile;
    private final int columns;
    private final int rows;
    private final Layer[] layers = new Layer[Profile.values().length];

    private long revision = Long.MIN_VALUE;

    public RoomPlatformMap(CollisionWorld terrain) {
        this.terrain = terrain;
        tile = terrain.getTileSize();
        columns = (int) (terrain.getWidth() / tile);
        rows = (int) (terrain.getHeight() / tile);
    }

    private void refreshIfNeeded() {
        long current = terrain.getCollisionRevision();
        if (revision == current) return;
        float[][] clearance = new float[rows][columns];
        boolean[][] supported = new boolean[rows][columns];

        for (int row = rows - 1; row >= 0; row--) {
            for (int col = 0; col < columns; col++) {
                float centerX = (col + 0.5f) * tile;
                float footY = row * tile;
                if (!terrain.containsBounds(centerX, footY, 0.0625f, tile)
                        || terrain.getTileType(col, row).blocksFromBelow()) continue;
                clearance[row][col] = tile + (row + 1 < rows ? clearance[row + 1][col] : 0);
                supported[row][col] = TerrainQueries.hasSupportAt(terrain, centerX, footY);
            }
        }

        int[][] platformAbove = projectPlatforms(terrain, clearance, supported);
        for (Profile profile : Profile.values()) {
            layers[profile.ordinal()] = buildLayer(profile.height, clearance, supported, platformAbove);
        }
        revision = current;
    }

    /** Finds the span for explicit world-space feet coordinates, or null without a valid support. */
    public Span spanAt(Profile profile, float x, float footY) {
        refreshIfNeeded();
        int col = (int) Math.floor(x / tile);
        int row = Math.round(footY / tile);
        if (row < 0 || row >= rows || col < 0 || col >= columns
                || Math.abs(footY - row * tile) > SUPPORT_HEIGHT_TOLERANCE) return null;
        return layers[profile.ordinal()].bySupport()[row][col];
    }

    /** Returns the walking span directly under the cell containing the point. */
    public Span spanAtCell(Profile profile, float x, float y) {
        return spanAt(profile, x, (float) Math.floor(y / tile) * tile);
    }

    public List<Span> spans(Profile profile) {
        refreshIfNeeded();
        return layers[profile.ordinal()].spans();
    }

    public List<VerticalLink> verticalLinks(Profile profile) {
        refreshIfNeeded();
        return layers[profile.ordinal()].links();
    }

    private int[][] projectPlatforms(CollisionWorld terrain, float[][] clearance, boolean[][] supported) {
        int[][] platformAbove = new int[rows][columns];
        for (int col = 0; col < columns; col++) {
            int platform = 0;
            for (int row = rows - 1; row >= 0; row--) {
                if (clearance[row][col] == 0) {
                    platform = 0;
                } else if (supported[row][col]) {
                    platformAbove[row][col] = platform;
                    platform = row > 0 && terrain.getTileType(col, row - 1).supportsTop()
                            && !terrain.getTileType(col, row - 1).blocksFromBelow() ? row : 0;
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
                } while (col < columns && supported[row][col] && clearance[row][col] >= height
                        && !wallAtBoundary(row,col,height));
                Span span = new Span(first * tile, col * tile, row * tile,
                        endAt(clearance[row], first - 1, height, row, -1), endAt(clearance[row], col, height, row, 1),
                        gapWidth(clearance[row], supported[row], first - 1, -1, height, row),
                        gapWidth(clearance[row], supported[row], col, 1, height, row));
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

    private boolean wallAtBoundary(int footRow, int boundary, float height) {
        for (int row = footRow; row < Math.min(rows, footRow + (int)Math.ceil(height/tile)); row++) {
            if (terrain.getTileType(boundary,row).blocksFromLeft()
                    || terrain.getTileType(boundary-1,row).blocksFromRight()) return true;
        }
        return false;
    }

    private End endAt(float[] clearance, int column, float height, int row, int direction) {
        return column < 0 || column >= columns || clearance[column] < height
                || wallAtBoundary(row,direction < 0 ? column+1 : column,height) ? End.WALL : End.EDGE;
    }

    private float gapWidth(float[] clearance, boolean[] supported, int start, int direction, float height, int row) {
        for (int col = start; endAt(clearance, col, height, row, direction) == End.EDGE; col += direction) {
            if (supported[col]) return Math.abs(col - start) * tile;
        }
        return -1;
    }
}
