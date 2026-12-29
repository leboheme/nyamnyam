package com.aramirezochoa.nyamnyam.screen.game.room;

/** Actor surface materials and import codes for older room catalogs; terrain faces use TileType. */
public enum RoomMaterial {
    DEFAULT(TileType.NONE),
    SOLID(TileType.SOLID),
    /** Import marker for old catalogs; RoomLoader expands it into full solid cells. */
    UPPER_HALF(TileType.SOLID),
    SLAB(TileType.SOFT),
    PLATFORM(TileType.SOFT),
    REBOUND(TileType.NONE); // Actor surfaces such as bubbles.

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
