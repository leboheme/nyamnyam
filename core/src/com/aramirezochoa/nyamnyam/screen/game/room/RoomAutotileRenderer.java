package com.aramirezochoa.nyamnyam.screen.game.room;

import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.graphics.g2d.TextureRegion;

/** Draws the theme's complete terrain tiles from the room's authored collision grid. */
final class RoomAutotileRenderer {
    private final TextureRegion[] solid = new TextureRegion[16];
    private final TextureRegion[] base = new TextureRegion[4];
    private final TextureRegion[] top = new TextureRegion[4];
    private final TextureRegion corner;
    private final long seed;

    RoomAutotileRenderer(TextureAtlas atlas, long seed) {
        this.seed = seed;
        for (int i = 0; i < solid.length; i++) solid[i] = require(atlas, "ENV_ROOM_SOLID_" + i);
        for (int i = 0; i < base.length; i++) base[i] = require(atlas, "ENV_ROOM_BASE_" + i);
        String[] names = {"SINGLE", "LEFT", "MIDDLE", "RIGHT"};
        for (int i = 0; i < top.length; i++) top[i] = require(atlas, "ENV_ROOM_TOP_" + names[i]);
        corner = require(atlas, "ENV_ROOM_INNER_CORNER");
    }

    private static TextureRegion require(TextureAtlas atlas, String name) {
        TextureRegion region = atlas.findRegion(name);
        if (region == null || region.getRegionWidth() != 32 || region.getRegionHeight() != 32)
            throw new IllegalArgumentException("Missing or incorrectly sized room tile: " + name);
        return region;
    }

    void render(RoomInstance room, SpriteBatch batch) {
        float tile = room.getTileSize();
        for (int row = 0; row < room.getHeight(); row++) for (int col = 0; col < room.getWidth(); col++) {
            TileType type = room.getCollisionTypeAt(col, row);
            if (type != TileType.SOLID && type != TileType.TOP) continue;
            // Dynamic blocks draw themselves and must not also render as terrain.
            if (isBreakable(room, col, row)) continue;
            float x = (col + 1) * tile, y = (room.getHeight() - row) * tile;
            if (type == TileType.TOP) {
                boolean left = connectsTop(room, col - 1, row), right = connectsTop(room, col + 1, row);
                batch.draw(top[left ? (right ? 2 : 3) : (right ? 1 : 0)], x, y, tile, tile);
            } else {
                long hash = seed ^ ((long) col * 0x9E3779B97F4A7C15L) ^ ((long) row * 0xC2B2AE3D27D4EB4FL);
                hash = (hash ^ (hash >>> 30)) * 0xBF58476D1CE4E5B9L;
                hash = (hash ^ (hash >>> 27)) * 0x94D049BB133111EBL;
                hash ^= hash >>> 31;
                int roll = (int) Long.remainderUnsigned(hash, 10);
                batch.draw(base[roll < 7 ? 0 : roll - 6], x, y, tile, tile);
                boolean n = isSolid(room, col, row - 1), e = isSolid(room, col + 1, row);
                boolean s = isSolid(room, col, row + 1), w = isSolid(room, col - 1, row);
                batch.draw(solid[(n ? 8 : 0) | (s ? 4 : 0) | (e ? 2 : 0) | (w ? 1 : 0)], x, y, tile, tile);
                if (n && w && !isSolid(room, col - 1, row - 1)) drawCorner(batch, x, y, tile, 0);
                if (n && e && !isSolid(room, col + 1, row - 1)) drawCorner(batch, x, y, tile, 270);
                if (s && e && !isSolid(room, col + 1, row + 1)) drawCorner(batch, x, y, tile, 180);
                if (s && w && !isSolid(room, col - 1, row + 1)) drawCorner(batch, x, y, tile, 90);
            }
        }
    }

    private void drawCorner(SpriteBatch batch, float x, float y, float tile, float rotation) {
        batch.draw(corner, x, y, tile / 2, tile / 2, tile, tile, 1, 1, rotation);
    }

    private boolean isBreakable(RoomInstance room, int x, int y) {
        for (BreakableBlockSpawn block : room.getBreakableBlocks())
            if (block.x() == x && block.y() == room.getHeight() - y - 1) return true;
        return false;
    }

    private boolean isSolid(RoomInstance room, int x, int y) {
        if (y < 0 || y >= room.getHeight()) return false;
        if (x < 0 || x >= room.getWidth()) return true;
        return room.getCollisionTypeAt(x, y) == TileType.SOLID && !isBreakable(room, x, y);
    }

    private boolean connectsTop(RoomInstance room, int x, int y) {
        if (y < 0 || y >= room.getHeight()) return false;
        if (x < 0 || x >= room.getWidth()) return true;
        TileType type = room.getCollisionTypeAt(x, y);
        return type == TileType.TOP || (type == TileType.SOLID && !isBreakable(room, x, y));
    }
}
