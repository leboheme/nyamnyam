package com.aramirezochoa.nyamnyam.screen.game.room;

/** One oriented mouth of an intra-room portal pair. */
public final class RoomPortal {
    public enum Direction {
        UP(0, 1), DOWN(0, -1), LEFT(-1, 0), RIGHT(1, 0);
        public final int x, y;
        Direction(int x, int y) { this.x = x; this.y = y; }
    }

    private final float x, y, length;
    private final Direction direction;
    private RoomPortal destination;

    RoomPortal(RoomPortalConfig config, float authoredTileSize) {
        x = config.x / authoredTileSize + com.aramirezochoa.nyamnyam.Constant.TILE_SIZE;
        y = config.y / authoredTileSize + com.aramirezochoa.nyamnyam.Constant.TILE_SIZE;
        length = config.length / authoredTileSize;
        direction = config.direction;
    }

    public void connect(RoomPortal other) {
        if (other == null || other == this || length != other.length) {
            throw new IllegalArgumentException("Portal connection requires two equally sized mouths");
        }
        destination = other;
    }
    public RoomPortal getDestination() { return destination; }
    public float getX() { return x; }
    public float getY() { return y; }
    public float getLength() { return length; }
    public Direction getDirection() { return direction; }
}
