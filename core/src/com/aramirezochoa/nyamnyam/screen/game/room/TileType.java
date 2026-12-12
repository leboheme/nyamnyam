package com.aramirezochoa.nyamnyam.screen.game.room;

/** Directional terrain faces shared by collision resolution and read-only queries. */
public enum TileType {
    SOLID,
    SLAB,
    PLATFORM,
    NO_BLOCK;

    public boolean blocksFromBelow() { return this == SOLID || this == SLAB; }
    public boolean supportsTop() { return this != NO_BLOCK; }
    public boolean blocksFromLeft() { return this == SOLID; }
    public boolean blocksFromRight() { return blocksFromLeft(); }

    /** Bottom of the solid volume, as a fraction of the cell height. */
    public float solidBottomFraction() { return this == SOLID ? 0f : 1f; }
}
