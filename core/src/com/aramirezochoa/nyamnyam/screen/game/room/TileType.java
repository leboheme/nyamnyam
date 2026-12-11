package com.aramirezochoa.nyamnyam.screen.game.room;

/** Directional terrain faces shared by collision resolution and read-only queries. */
public enum TileType {
    SOLID,
    UPPER_HALF,
    SLAB,
    PLATFORM,
    NO_BLOCK;

    public boolean blocksFromBelow() { return this == SOLID || this == UPPER_HALF || this == SLAB; }
    public boolean supportsTop() { return this != NO_BLOCK; }
    public boolean blocksFromLeft() { return this == SOLID || this == UPPER_HALF; }
    public boolean blocksFromRight() { return blocksFromLeft(); }

    /** Bottom of the solid volume, as a fraction of the cell height. */
    public float solidBottomFraction() { return this == UPPER_HALF ? 0.5f : this == SOLID ? 0f : 1f; }
}
