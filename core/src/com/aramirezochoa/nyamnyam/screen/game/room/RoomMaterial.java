package com.aramirezochoa.nyamnyam.screen.game.room;

import com.aramirezochoa.nyamnyam.screen.game.core.TileType;

/** Semantic cell materials used by authored room data. */
public enum RoomMaterial {
    SOLID(TileType.SOLID),
    PLATFORM(TileType.PLATFORM),
    REBOUND(TileType.NO_BLOCK);

    private final TileType collisionType;

    RoomMaterial(TileType collisionType) {
        this.collisionType = collisionType;
    }

    /** Optical occlusion is independent of directional collision faces. */
    public boolean blocksSight() { return this != REBOUND; }

    public TileType getCollisionType() { return collisionType; }
}
