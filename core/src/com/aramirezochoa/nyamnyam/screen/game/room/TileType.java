package com.aramirezochoa.nyamnyam.screen.game.room;

import static com.aramirezochoa.nyamnyam.Constant.COLLISION_EPSILON;

/** Independent terrain faces and a fully occupied SOLID cell. */
public enum TileType {
    NO_BLOCK(0), TOP(1), LEFT(2), TOP_LEFT(3), RIGHT(4), TOP_RIGHT(5), LEFT_RIGHT(6), TOP_LEFT_RIGHT(7), SOLID(15),
    SOFT_TOP(17), SOFT_LEFT(18), SOFT_TOP_LEFT(19), SOFT_RIGHT(20), SOFT_TOP_RIGHT(21),
    SOFT_LEFT_RIGHT(22), SOFT_TOP_LEFT_RIGHT(23), SOFT_SOLID(31);

    private static final int SOFT_FLAG = 16;
    private static final TileType[] TYPES = new TileType[32];

    static {
        for (TileType type : values()) TYPES[type.mask] = type;
    }

    private final int mask;
    TileType(int mask) { this.mask = mask; }
    public int getMask() { return mask; }
    public int faceMask() { return mask & ~SOFT_FLAG; }
    public boolean isSoft() { return (mask & SOFT_FLAG) != 0; }

    public static TileType fromMask(int mask) {
        if (mask < 0 || mask >= TYPES.length || TYPES[mask] == null)
            throw new IllegalArgumentException("Invalid collision mask: " + mask);
        return TYPES[mask];
    }

    public boolean blocksFromBelow() { return (mask & 8) != 0; }
    public boolean supportsTop() { return (mask & 1) != 0; }
    public boolean blocksFromLeft() { return (mask & 2) != 0; }
    public boolean blocksFromRight() { return (mask & 4) != 0; }

    /** Strict intersection with authored face segments or a fully occupied SOLID cell. */
    public boolean overlaps(float x, float y, float width, float height, float tx, float ty, float tile) {
        float e = COLLISION_EPSILON;
        boolean vertical = y + height > ty + e && y < ty + tile - e;
        if (blocksFromBelow()) return vertical && x + width > tx + e && x < tx + tile - e;
        return (supportsTop() && x + width > tx + e && x < tx + tile - e
                    && y < ty + tile - e && y + height > ty + tile + e)
                || (vertical && blocksFromLeft() && x < tx - e && x + width > tx + e)
                || (vertical && blocksFromRight() && x < tx + tile - e && x + width > tx + tile + e);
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
