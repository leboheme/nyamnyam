package com.aramirezochoa.nyamnyam.screen.game.run.enemy;

import com.badlogic.gdx.math.Rectangle;
import com.aramirezochoa.nyamnyam.screen.game.core.CollisionWorld;
import com.aramirezochoa.nyamnyam.screen.game.core.TileType;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.avatar.GameWrapperAssistant;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.avatar.enemy.Enemy;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.avatar.types.DirectionType;

/** Read-only local terrain queries, independent of an enemy's decisions. */
public final class EnemyPerception {
    private static final int NO_WALL = Integer.MIN_VALUE;
    private EnemyPerception() { }

    /** Tests support below the leading foot after the requested horizontal step. */
    public static boolean hasGroundAhead(Enemy enemy, float step) {
        CollisionWorld world = enemy.getParent().getCollisionWorld();
        float inset = GameWrapperAssistant.FLOOR_SUPPORT_INSET;
        float x = enemy.position.x + step + (enemy.getLookingAt() == DirectionType.RIGHT
                ? enemy.dimension.x - inset : inset);
        float y = enemy.position.y;
        // The enclosure (including exclusion tops) is also supporting geometry.
        if (!world.containsBounds(x, y - 0.02f, 0.01f, 0.01f)) return true;
        int tile = world.getTileSize();
        int tx = (int) Math.floor(x / tile);
        int ty = (int) Math.floor((y - 0.02f) / tile);
        if (!world.hasTile(tx, ty) || Math.abs((ty + 1) * tile - y) > 0.05f) return false;
        TileType type = world.getTileType(tx, ty);
        return supportsTop(type);
    }

    public static boolean hasWallAhead(Enemy enemy, float distance) {
        CollisionWorld world = enemy.getParent().getCollisionWorld();
        float dx = enemy.getLookingAt() == DirectionType.RIGHT ? distance : -distance;
        int steps = Math.max(1, (int) Math.ceil(distance / (world.getTileSize() / 2f)));
        Rectangle tileBounds = new Rectangle();
        for (int i = 1; i <= steps; i++) {
            float x = enemy.position.x + dx * i / steps;
            if (!world.containsBounds(x, enemy.position.y, enemy.dimension.x, enemy.dimension.y)) return true;
            float side = dx > 0 ? x + enemy.dimension.x : x;
            int col = (int) Math.floor(side / world.getTileSize());
            for (int row = (int) Math.floor(enemy.position.y / world.getTileSize());
                 row <= (int) Math.floor((enemy.position.y + enemy.dimension.y - 0.01f) / world.getTileSize()); row++) {
                if (!world.hasTile(col, row)) continue;
                tileBounds.set(col * world.getTileSize(), row * world.getTileSize(), world.getTileSize(), world.getTileSize());
                if (world.getTileType(col, row).checkCollisionX(enemy.position.x + enemy.dimension.x / 2,
                        enemy.position.y, side, enemy.position.y + 5, tileBounds)) return true;
            }
        }
        return false;
    }

    /** Geometric rule of thumb, not a prediction of the jump's trajectory. */
    public static boolean canJumpOverWall(Enemy enemy, float maxHeight, float maxWidth) {
        if (!enemy.grounded || enemy.isInPortalTransit()) return false;
        CollisionWorld world = enemy.getParent().getCollisionWorld();
        int tile = world.getTileSize();
        int direction = enemy.getLookingAt() == DirectionType.RIGHT ? 1 : -1;
        float front = enemy.position.x + (direction > 0 ? enemy.dimension.x : 0);
        int row = (int) Math.floor((enemy.position.y + 0.01f) / tile);
        int wallCol = NO_WALL;
        // Look only one body width ahead, at foot height.
        for (float distance = 0; distance <= enemy.dimension.x; distance += 1) {
            int col = (int) Math.floor((front + direction * (distance + 0.01f)) / tile);
            if (world.hasTile(col, row)) {
                wallCol = col;
                break;
            }
        }
        if (wallCol == NO_WALL) return false; // Includes enclosure walls: do not try to jump out.
        int lastCol = wallCol;
        float highestTop = enemy.position.y;
        int maxColumns = (int) Math.floor(maxWidth / tile);
        for (int count = 0; ; count++) {
            int col = wallCol + direction * count;
            if (!world.hasTile(col, row)) break;
            if (count >= maxColumns) return false;
            int topRow = row;
            while (world.hasTile(col, topRow)) {
                float top = (topRow + 1) * tile;
                if (top - enemy.position.y > maxHeight + 0.01f) return false;
                highestTop = Math.max(highestTop, top);
                topRow++;
            }
            if (!supportsTop(world.getTileType(col, topRow - 1))) return false;
            lastCol = col;
        }
        // Room above takeoff and above the obstacle, with one extra body-height margin.
        float clearance = enemy.dimension.y * 2;
        if (!world.containsBounds(enemy.position.x, enemy.position.y, enemy.dimension.x,
                highestTop - enemy.position.y + clearance)) return false;
        if (!clearBody(world, enemy.position.x, enemy.position.y,
                enemy.dimension.x, highestTop - enemy.position.y + clearance)) return false;
        float left = Math.min(wallCol, lastCol) * tile;
        float right = (Math.max(wallCol, lastCol) + 1) * tile;
        return world.containsBounds(left, highestTop, right - left, clearance)
                && clearBody(world, left, highestTop, right - left, clearance);
    }

    private static boolean supportsTop(TileType type) {
        return type == TileType.TOP || type == TileType.TOP_LEFT
                || type == TileType.TOP_RIGHT || type == TileType.TOP_BOTH;
    }

    private static boolean clearBody(CollisionWorld world, float x, float y, float width, float height) {
        int tile = world.getTileSize();
        for (int col = (int) Math.floor((x + 0.01f) / tile); col <= (int) Math.floor((x + width - 0.01f) / tile); col++) {
            for (int row = (int) Math.floor((y + 0.01f) / tile); row <= (int) Math.floor((y + height - 0.01f) / tile); row++) {
                if (world.hasTile(col, row)) return false;
            }
        }
        return true;
    }
}
