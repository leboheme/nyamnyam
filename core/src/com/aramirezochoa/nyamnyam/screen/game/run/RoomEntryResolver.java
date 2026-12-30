package com.aramirezochoa.nyamnyam.screen.game.run;

import com.aramirezochoa.nyamnyam.screen.game.room.RoomCollisionWorld;
import com.aramirezochoa.nyamnyam.screen.game.room.TileType;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomConnector;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomInstance;
import com.aramirezochoa.nyamnyam.screen.game.room.TerrainQueries;
import com.badlogic.gdx.math.Vector2;

import java.util.function.IntPredicate;

/** Finds clear player positions using room geometry, without authored arrival points. */
public final class RoomEntryResolver {
    private static final float EDGE_INSET = 0.03125f;

    private RoomEntryResolver() { }

    public static Vector2 atConnector(RoomInstance room, RoomConnector connector, float width, float height) {
        return atConnector(entryWorld(room, id -> false), connector, width, height);
    }

    public static Vector2 atConnector(PlacedRoom placement, RoomConnector connector, float width, float height) {
        return atConnector(entryWorld(placement.getRoom(), placement::isBlockDestroyed), connector, width, height);
    }

    private static Vector2 atConnector(RoomCollisionWorld world, RoomConnector connector, float width, float height) {
        float tile = world.getTileSize();
        float left = connector.getX() + tile;
        float bottom = connector.getY() + tile;
        char side = connector.getSlot().charAt(0);
        if (side == 'W' || side == 'E') {
            float x = side == 'W' ? left + EDGE_INSET : left - width - EDGE_INSET;
            for (float offset : new float[]{0, tile / 2f}) {
                float y = bottom + offset;
                if (y + height <= bottom + connector.getHeight() - tile / 2f
                        && world.containsBounds(x, y, width, height) && avoidsSolid(world, x, y, width, height)) {
                    return new Vector2(x, y);
                }
            }
        } else {
            float x = left + (connector.getWidth() - width) / 2f;
            if (width <= connector.getWidth() && height <= connector.getHeight()
                    && world.containsBounds(x, bottom, width, height)
                    && avoidsSolid(world, x, bottom, width, height)) return new Vector2(x, bottom);
            // Fall back to the sides if the doorway itself is obstructed.
            float[] sides = {left - width - EDGE_INSET, left + connector.getWidth() + EDGE_INSET};
            for (float sideX : sides) {
                if (clear(world, sideX, bottom, width, height) && supported(world, sideX, bottom, width)) {
                    return new Vector2(sideX, bottom);
                }
            }
            for (float sideX : sides) {
                if (clear(world, sideX, bottom, width, height)) return new Vector2(sideX, bottom);
            }
        }
        if (connector.getWidth() > 0) {
            float x = left + (connector.getWidth() - width) / 2f;
            if (width <= connector.getWidth() && height <= connector.getHeight()
                    && world.containsBounds(x, bottom, width, height)
                    && avoidsSolid(world, x, bottom, width, height)) return new Vector2(x, bottom);
        }
        throw new IllegalStateException("No clear entry at connector " + connector.getSlot());
    }

    public static Vector2 initial(RoomInstance room, float width, float height) {
        return initial(entryWorld(room, id -> false), width, height);
    }

    public static Vector2 initial(PlacedRoom placement, float width, float height) {
        return initial(entryWorld(placement.getRoom(), placement::isBlockDestroyed), width, height);
    }

    private static Vector2 initial(RoomCollisionWorld world, float width, float height) {
        float tile = world.getTileSize();
        Vector2 best = null;
        float bestScore = Float.POSITIVE_INFINITY;
        float targetX = world.getWidth() / 2f - width / 2f;
        float targetY = Math.min(world.getHeight() / 4f, 3f);
        for (float y = tile; y + height <= world.getHeight() - tile; y += tile / 2f) {
            for (float x = tile; x + width <= world.getWidth() - tile; x += tile / 2f) {
                if (!clear(world, x, y, width, height) || !supported(world, x, y, width)) continue;
                float score = Math.abs(x - targetX) + Math.abs(y - targetY);
                if (score < bestScore) {
                    bestScore = score;
                    best = new Vector2(x, y);
                }
            }
        }
        if (best == null) throw new IllegalStateException("No clear initial spawn in modular room");
        return best;
    }

    /** Entry resolution precedes actor creation; inspect the authored, still-intact blocks. */
    private static RoomCollisionWorld entryWorld(RoomInstance room, IntPredicate destroyed) {
        return new RoomCollisionWorld(room) {
            @Override public TileType getTileType(int x, int y) {
                for (var block : room.getBreakableBlocks()) {
                    if (block.x() + 1 == x && block.y() + 1 == y && !destroyed.test(block.id()))
                        return TileType.SOLID;
                }
                return super.getTileType(x, y);
            }
        };
    }

    private static boolean avoidsSolid(RoomCollisionWorld world, float x, float y, float width, float height) {
        float tile = world.getTileSize();
        for (int row = (int) Math.floor(y / tile); row < Math.ceil((y + height) / tile); row++) {
            for (int col = (int) Math.floor(x / tile); col < Math.ceil((x + width) / tile); col++) {
                if (world.getTileType(col, row).blocksFromBelow()
                        && TileType.SOLID.overlaps(x, y, width, height, col * tile, row * tile, tile)) return false;
            }
        }
        return true;
    }

    private static boolean clear(RoomCollisionWorld world, float x, float y, float width, float height) {
        if (!world.containsBounds(x, y, width, height)) return false;
        return TerrainQueries.isAreaClear(world,x,y,width,height);
    }

    private static boolean supported(RoomCollisionWorld world, float x, float y, float width) {
        float tile = world.getTileSize();
        int underX = (int) Math.floor((x + width / 2f) / tile);
        int underY = (int) Math.floor((y - EDGE_INSET / 2f) / tile);
        return world.getTileType(underX, underY).supportsTop() || y == tile;
    }
}
