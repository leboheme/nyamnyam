package com.aramirezochoa.nyamnyam.screen.game.room;

import com.aramirezochoa.nyamnyam.screen.game.core.TileType;

/** Collision materials shared by room cells and runtime actor boxes. */
public enum RoomMaterial {
    DEFAULT(TileType.NO_BLOCK),
    SOLID(TileType.SOLID),
    PLATFORM(TileType.PLATFORM),
    REBOUND(TileType.NO_BLOCK);

    private final TileType collisionType;

    RoomMaterial(TileType collisionType) {
        this.collisionType = collisionType;
    }

    /** Optical occlusion is independent of directional collision faces. */
    public boolean blocksSight() { return this == SOLID || this == PLATFORM; }

    public boolean supportsTop() { return collisionType.supportsTop(); }
    public boolean blocksOccupancy() { return collisionType.blocksFromBelow(); }

    public TileType getCollisionType() { return collisionType; }
}
