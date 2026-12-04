package com.aramirezochoa.nyamnyam.screen.game.room;

/** Tile collision queries for runtime room geometry. */
public interface CollisionWorld {
    int getTileSize();
    float getWidth();
    float getHeight();
    boolean hasTile(int x, int y);
    TileType getTileType(int x, int y);
    boolean isEnclosed();

    /** Optical occlusion, separate from directional movement collision. */
    default boolean blocksSight(int x, int y) {
        int tile = getTileSize();
        return hasTile(x, y) || !containsBounds((x + 0.5f) * tile, (y + 0.5f) * tile, 0.01f, 0.01f);
    }

    /** Containment is separate from terrain tiles. */
    default boolean containsBounds(float x, float y, float width, float height) { return true; }
}
