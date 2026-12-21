package com.aramirezochoa.nyamnyam.screen.game.room;

import static com.aramirezochoa.nyamnyam.Constant.COLLISION_EPSILON;

/** Tile collision queries for runtime room geometry. */
public interface CollisionWorld {
    float getTileSize();
    float getWidth();
    float getHeight();
    boolean hasTile(int x, int y);
    TileType getTileType(int x, int y);
    boolean isEnclosed();
    default long getCollisionRevision() { return 0; }

    /** Optical occlusion, separate from directional movement collision. */
    default boolean blocksSight(int x, int y) {
        float tile = getTileSize();
        return hasTile(x, y) || !containsBounds((x + 0.5f) * tile, (y + 0.5f) * tile, COLLISION_EPSILON, COLLISION_EPSILON);
    }

    /** Containment is separate from terrain tiles. */
    default boolean containsBounds(float x, float y, float width, float height) { return true; }
}
