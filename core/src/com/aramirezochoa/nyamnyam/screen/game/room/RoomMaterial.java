package com.aramirezochoa.nyamnyam.screen.game.room;

/** Collision materials shared by room cells and runtime actor boxes. */
public enum RoomMaterial {
    DEFAULT(TileType.NO_BLOCK),
    SOLID(TileType.SOLID),
    /** Import marker for old catalogs; RoomLoader expands it into full solid cells. */
    UPPER_HALF(TileType.SOLID),
    SLAB(TileType.SLAB),
    PLATFORM(TileType.PLATFORM),
    REBOUND(TileType.NO_BLOCK); // Actor surfaces such as bubbles.

    private final TileType collisionType;

    RoomMaterial(TileType collisionType) {
        this.collisionType = collisionType;
    }

    /** Optical occlusion is independent of directional collision faces. */
    public boolean blocksSight() { return this == SOLID || this == UPPER_HALF || this == SLAB || this == PLATFORM; }

    public boolean supportsTop() { return collisionType.supportsTop(); }
    public boolean blocksOccupancy() { return collisionType.blocksFromLeft(); }

    public TileType getCollisionType() { return collisionType; }
}
