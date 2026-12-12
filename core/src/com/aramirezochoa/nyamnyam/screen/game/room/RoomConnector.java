package com.aramirezochoa.nyamnyam.screen.game.room;

/** Available authored door slot, whether or not the area connects it. */
public class RoomConnector {
    public enum Side {
        WEST(-1, 0), EAST(1, 0), NORTH(0, 1), SOUTH(0, -1);
        public final int x, y;
        Side(int x, int y) { this.x = x; this.y = y; }
        public Side opposite() {
            switch (this) {
                case WEST: return EAST;
                case EAST: return WEST;
                case NORTH: return SOUTH;
                default: return NORTH;
            }
        }
    }

    private final String slot;
    private final int moduleX;
    private final int moduleY;
    private final float x;
    private final float y;
    private final float width;
    private final float height;

    RoomConnector(RoomConnectorConfig config, float authoredTileSize) {
        slot = config.slot;
        moduleX = config.moduleX;
        moduleY = config.moduleY;
        x = config.x / authoredTileSize;
        y = config.y / authoredTileSize;
        width = config.width / authoredTileSize;
        height = config.height / authoredTileSize;
    }

    public Side getSide() {
        switch (slot.charAt(0)) {
            case 'W': return Side.WEST;
            case 'E': return Side.EAST;
            case 'N': return Side.NORTH;
            case 'S': return Side.SOUTH;
            default: throw new IllegalStateException("Invalid connector side: " + slot);
        }
    }

    public String getSlot() { return slot; }
    public int getModuleX() { return moduleX; }
    public int getModuleY() { return moduleY; }
    public float getX() { return x; }
    public float getY() { return y; }
    public float getWidth() { return width; }
    public float getHeight() { return height; }
}
