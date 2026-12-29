package com.aramirezochoa.nyamnyam.screen.game.room;

import static com.aramirezochoa.nyamnyam.Constant.COLLISION_EPSILON;

/** Collision cells shared by room data and dynamic terrain. */
public enum TileType {
    NONE, SOFT, SOLID;

    public static TileType fromId(int id) {
        return switch (id) {
            case 0 -> NONE;
            case 1 -> SOFT;
            case 2 -> SOLID;
            default -> throw new IllegalArgumentException("Invalid collision type ID: " + id);
        };
    }

    public boolean blocksFromBelow() { return this == SOLID; }
    public boolean supportsTop() { return this != NONE; }
    public boolean blocksFromLeft() { return this == SOLID; }
    public boolean blocksFromRight() { return this == SOLID; }

    /** Strict intersection with a platform surface or solid cell. */
    public boolean overlaps(float x, float y, float width, float height, float tx, float ty, float tile) {
        float e = COLLISION_EPSILON;
        if (this == NONE || x >= tx + tile - e || x + width <= tx + e) return false;
        float bottom = this == SOLID ? ty : ty + tile;
        return y < ty + tile - e && y + height > bottom + e;
    }

    /** Swept contact with a face from its blocking direction, including tangential motion. */
    public boolean crosses(float x, float y, float width, float height, float dx, float dy,
                           float tx, float ty, float tile) {
        float e = COLLISION_EPSILON;
        if (blocksFromBelow() && overlaps(x, y, width, height, tx, ty, tile)) return true;
        if (dy > 0 && blocksFromBelow() && y + height <= ty + e && y + height + dy > ty + e) {
            float cx = x + dx * Math.max(0, (ty - y - height) / dy);
            if (cx < tx + tile - e && cx + width > tx + e) return true;
        }
        if (dx > 0 && blocksFromLeft() && x + width <= tx + e && x + width + dx > tx + e) {
            float cy = y + dy * Math.max(0, (tx - x - width) / dx);
            if (cy < ty + tile - e && cy + height > ty + e) return true;
        }
        if (dx < 0 && blocksFromRight() && x >= tx + tile - e && x + dx < tx + tile - e) {
            float cy = y + dy * Math.max(0, (tx + tile - x) / dx);
            if (cy < ty + tile - e && cy + height > ty + e) return true;
        }
        if (dy < 0 && supportsTop() && y >= ty + tile - e && y + dy < ty + tile - e) {
            float cx = x + dx * Math.max(0, (ty + tile - y) / dy);
            if (cx < tx + tile - e && cx + width > tx + e) return true;
        }
        return false;
    }
}
