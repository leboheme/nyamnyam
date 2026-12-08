package com.aramirezochoa.nyamnyam.screen.game.room;

import com.aramirezochoa.nyamnyam.screen.game.run.actor.DirectionType;
import com.badlogic.gdx.math.Rectangle;

import static com.aramirezochoa.nyamnyam.Constant.COLLISION_EPSILON;

/**
 * Read-only terrain geometry. Bounds are tiles; directions are explicit.
 * Queries allocate no objects and observe CollisionWorld's current collision cache.
 * They neither inspect factions/AI states nor execute or simulate movement.
 */
public final class TerrainQueries {
    private static final int NO_WALL = Integer.MIN_VALUE;

    private TerrainQueries() {
    }

    /**
     * Support under the leading foot after a nonnegative horizontal distance.
     */
    public static boolean hasGroundAhead(CollisionWorld world, Rectangle body, DirectionType direction,
                                         float distance, float footInset) {
        float inset = Math.min(footInset, body.width / 2);
        float x = direction == DirectionType.RIGHT
                ? body.x + body.width - inset + distance : body.x + inset - distance;
        return hasSupportAt(world, x, body.y);
    }

    /**
     * Terrain top or enclosure surface directly below a point inside the playable area.
     */
    public static boolean hasSupportAt(CollisionWorld world, float x, float footY) {
        if (!world.containsBounds(x, footY, COLLISION_EPSILON, COLLISION_EPSILON)) return false;
        if (!world.containsBounds(x, footY - 2 * COLLISION_EPSILON, COLLISION_EPSILON, COLLISION_EPSILON)) return true;
        int tile = world.getTileSize();
        int col = (int) Math.floor(x / tile);
        int row = (int) Math.floor((footY - 2 * COLLISION_EPSILON) / tile);
        return Math.abs((row + 1) * tile - footY) <= 5 * COLLISION_EPSILON
                && world.hasTile(col, row) && world.getTileType(col, row).supportsTop();
    }

    /**
     * Support anywhere along a horizontal segment in tiles. Equal ends query a point.
     */
    public static boolean hasSupportAt(CollisionWorld world, float leftX, float rightX, float footY) {
        if (leftX == rightX) return hasSupportAt(world, leftX, footY);
        if (!(leftX < rightX) || !Float.isFinite(leftX) || !Float.isFinite(rightX)) return false;
        int tile = world.getTileSize();
        int first = Math.max(0, (int) Math.floor(leftX / tile));
        int end = (int) Math.ceil(Math.min(rightX, world.getWidth()) / tile);
        for (int col = first; col < end; col++) {
            float left = Math.max(leftX, col * tile);
            float right = Math.min(rightX, (col + 1) * tile);
            if (hasSupportAt(world, left + (right - left) / 2, footY)) return true;
        }
        return false;
    }

    /**
     * Sweeps a horizontal body's full height through distinct grid columns.
     */
    public static boolean hasWallAhead(CollisionWorld world, Rectangle body, DirectionType direction,
                                       float distance) {
        boolean right = direction == DirectionType.RIGHT;
        float sweepX = right ? body.x : body.x - distance;
        if (!world.containsBounds(sweepX, body.y, body.width + distance, body.height)) return true;
        int tile = world.getTileSize();
        float front = right ? body.x + body.width : body.x;
        int first = (int) Math.floor((front + (right ? COLLISION_EPSILON : -COLLISION_EPSILON)) / tile);
        int last = (int) Math.floor((front + (right ? distance + COLLISION_EPSILON : -distance - COLLISION_EPSILON)) / tile);
        int bottom = (int) Math.floor((body.y + COLLISION_EPSILON) / tile);
        int top = (int) Math.floor((body.y + body.height - COLLISION_EPSILON) / tile);
        int step = right ? 1 : -1;
        for (int col = first; right ? col <= last : col >= last; col += step) {
            for (int row = bottom; row <= top; row++) {
                if (!world.hasTile(col, row)) continue;
                TileType type = world.getTileType(col, row);
                if (right ? type.blocksFromLeft() : type.blocksFromRight()) return true;
            }
        }
        return false;
    }

    /**
     * Conservative wall-size and clearance check, not guaranteed physical jump reach.
     * All distances are nonnegative tiles. Grounded/transit checks belong to callers.
     */
    public static boolean hasClearanceOverWall(CollisionWorld world, Rectangle body, DirectionType direction,
                                               float distance, float maxHeight, float maxWidth, float clearance) {
        int tile = world.getTileSize();
        boolean right = direction == DirectionType.RIGHT;
        int step = right ? 1 : -1;
        float front = right ? body.x + body.width : body.x;
        int first = (int) Math.floor((front + step * COLLISION_EPSILON) / tile);
        int last = (int) Math.floor((front + step * (distance + COLLISION_EPSILON)) / tile);
        int row = (int) Math.floor((body.y + COLLISION_EPSILON) / tile);
        int wallCol = NO_WALL;
        for (int col = first; right ? col <= last : col >= last; col += step) {
            if (!world.hasTile(col, row)) continue;
            TileType type = world.getTileType(col, row);
            if (right ? type.blocksFromLeft() : type.blocksFromRight()) {
                wallCol = col;
                break;
            }
        }
        if (wallCol == NO_WALL) return false;
        int lastCol = wallCol;
        float highestTop = body.y;
        int maxColumns = (int) Math.floor(maxWidth / tile);
        for (int count = 0; ; count++) {
            int col = wallCol + step * count;
            if (!world.hasTile(col, row)) break;
            if (count >= maxColumns) return false;
            int topRow = row;
            while (world.hasTile(col, topRow)) {
                float top = (topRow + 1) * tile;
                if (top - body.y > maxHeight + COLLISION_EPSILON) return false;
                highestTop = Math.max(highestTop, top);
                topRow++;
            }
            if (!world.getTileType(col, topRow - 1).supportsTop()) return false;
            lastCol = col;
        }
        if (!isAreaClear(world, body.x, body.y, body.width, highestTop - body.y + clearance)) return false;
        float left = Math.min(wallCol, lastCol) * tile;
        float width = (Math.abs(lastCol - wallCol) + 1) * tile;
        return isAreaClear(world, left, highestTop, width, clearance);
    }

    /**
     * No material and no excluded/outside cells. Stricter than one-way collision.
     */
    public static boolean isAreaClear(CollisionWorld world, float x, float y, float width, float height) {
        if (!world.containsBounds(x, y, width, height)) return false;
        int tile = world.getTileSize();
        int left = (int) Math.floor((x + COLLISION_EPSILON) / tile);
        int right = (int) Math.floor((x + width - COLLISION_EPSILON) / tile);
        int bottom = (int) Math.floor((y + COLLISION_EPSILON) / tile);
        int top = (int) Math.floor((y + height - COLLISION_EPSILON) / tile);
        for (int col = left; col <= right; col++) {
            for (int row = bottom; row <= top; row++) {
                if (world.hasTile(col, row) && (world.getTileType(col, row) != TileType.SLAB
                        || y + height > (row + 1) * tile + COLLISION_EPSILON)) return false;
            }
        }
        return true;
    }

    /**
     * Grid DDA: each crossed cell is checked once. Corner-touching opaque cells block sight.
     */
    public static boolean hasLineOfSight(CollisionWorld world, float fromX, float fromY, float toX, float toY) {
        int tile = world.getTileSize();
        int col = (int) Math.floor(fromX / tile), row = (int) Math.floor(fromY / tile);
        int endCol = (int) Math.floor(toX / tile), endRow = (int) Math.floor(toY / tile);
        float dx = toX - fromX, dy = toY - fromY;
        int sx = dx > 0 ? 1 : dx < 0 ? -1 : 0;
        int sy = dy > 0 ? 1 : dy < 0 ? -1 : 0;
        float stepX = sx == 0 ? Float.POSITIVE_INFINITY : Math.abs(tile / dx);
        float stepY = sy == 0 ? Float.POSITIVE_INFINITY : Math.abs(tile / dy);
        float nextX = sx == 0 ? Float.POSITIVE_INFINITY : ((col + (sx > 0 ? 1 : 0)) * tile - fromX) / dx;
        float nextY = sy == 0 ? Float.POSITIVE_INFINITY : ((row + (sy > 0 ? 1 : 0)) * tile - fromY) / dy;
        if (blocksSight(world, col, row, fromX, fromY, dx, dy)) return false;
        while (col != endCol || row != endRow) {
            float crossX = col == endCol ? Float.POSITIVE_INFINITY : nextX;
            float crossY = row == endRow ? Float.POSITIVE_INFINITY : nextY;
            if (crossX == crossY) {
                if (blocksSight(world, col + sx, row, fromX, fromY, dx, dy)
                        || blocksSight(world, col, row + sy, fromX, fromY, dx, dy)) return false;
                col += sx;
                row += sy;
                nextX += stepX;
                nextY += stepY;
            } else if (crossX < crossY) {
                col += sx;
                nextX += stepX;
            } else {
                row += sy;
                nextY += stepY;
            }
            if (blocksSight(world, col, row, fromX, fromY, dx, dy)) return false;
        }
        return true;
    }

    private static boolean blocksSight(CollisionWorld world, int col, int row,
                                       float x, float y, float dx, float dy) {
        if (!world.blocksSight(col, row)) return false;
        if (world.getTileType(col, row) != TileType.SLAB) return true;
        int tile = world.getTileSize();
        float line = (row + 1) * tile;
        float left = col * tile, right = left + tile;
        if (dy == 0) return y == line && Math.max(x, x + dx) >= left && Math.min(x, x + dx) <= right;
        float t = (line - y) / dy;
        float crossing = x + t * dx;
        return t >= 0 && t <= 1 && crossing >= left && crossing <= right;
    }
}
