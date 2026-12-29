package com.aramirezochoa.nyamnyam.screen.game.room;

import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.graphics.g2d.TextureRegion;

/** Draws the theme's complete terrain tiles from the room's authored collision grid. */
final class RoomAutotileRenderer {
    private final TextureRegion[] solid = new TextureRegion[16];
    private final TextureRegion[] base = new TextureRegion[4];
    private final TextureRegion[] soft = new TextureRegion[4];
    private final TextureRegion cornerTL, cornerTR, cornerBL, cornerBR;
    private final long seed;

    RoomAutotileRenderer(TextureAtlas atlas, long seed) {
        this.seed = seed;
        for (int i = 0; i < solid.length; i++) solid[i] = require(atlas, "ENV_ROOM_SOLID_" + i);
        for (int i = 0; i < base.length; i++) base[i] = require(atlas, "ENV_ROOM_BASE_" + i);
        String[] names = {"SINGLE", "LEFT", "MIDDLE", "RIGHT"};
        for (int i = 0; i < soft.length; i++) soft[i] = require(atlas, "ENV_ROOM_SOFT_" + names[i]);
        cornerTL = require(atlas, "ENV_ROOM_INNER_CORNER_TL");
        cornerTR = require(atlas, "ENV_ROOM_INNER_CORNER_TR");
        cornerBL = require(atlas, "ENV_ROOM_INNER_CORNER_BL");
        cornerBR = require(atlas, "ENV_ROOM_INNER_CORNER_BR");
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
            if (type != TileType.SOLID && type != TileType.SOFT) continue;
            // Dynamic blocks draw themselves and must not also render as terrain.
            if (isBreakable(room, col, row)) continue;
            float x = (col + 1) * tile, y = (room.getHeight() - row) * tile;
            if (type == TileType.SOFT) {
                boolean left = connectsSoft(room, col - 1, row), right = connectsSoft(room, col + 1, row);
                batch.draw(soft[left ? (right ? 2 : 3) : (right ? 1 : 0)], x, y, tile, tile);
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
                if (n && w && !isSolid(room, col - 1, row - 1)) batch.draw(cornerTL, x, y, tile, tile);
                if (n && e && !isSolid(room, col + 1, row - 1)) batch.draw(cornerTR, x, y, tile, tile);
                if (s && e && !isSolid(room, col + 1, row + 1)) batch.draw(cornerBR, x, y, tile, tile);
                if (s && w && !isSolid(room, col - 1, row + 1)) batch.draw(cornerBL, x, y, tile, tile);
            }
        }
    }

    private boolean isBreakable(RoomInstance room, int x, int y) {
        for (BreakableBlockSpawn block : room.getBreakableBlocks())
            if (block.x() == x && block.y() == room.getHeight() - y - 1) return true;
        return false;
    }

    private boolean isSolid(RoomInstance room, int x, int y) {
        if (y < 0) return true;
        if (y >= room.getHeight()) return false;
        if (x < 0 || x >= room.getWidth()) return true;
        return room.getCollisionTypeAt(x, y) == TileType.SOLID && !isBreakable(room, x, y);
    }

    private boolean connectsSoft(RoomInstance room, int x, int y) {
        if (y < 0 || y >= room.getHeight()) return false;
        if (x < 0 || x >= room.getWidth()) return true;
        return room.getCollisionTypeAt(x, y) == TileType.SOFT;
    }
}
