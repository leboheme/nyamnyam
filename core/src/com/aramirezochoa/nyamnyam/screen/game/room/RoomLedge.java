package com.aramirezochoa.nyamnyam.screen.game.room;

/** Strip of room geometry that provides an air-jump support. */
public record RoomLedge(Side side, float x, float y, float width, float height) {
    public enum Side { LEFT, RIGHT, TOP }

    boolean touches(float left, float bottom, float right, float top) {
        if (side == Side.TOP) {
            return right > x && left < x + width && top >= y && bottom < y + height;
        }
        return right >= x && left <= x + width && top > y && bottom < y + height;
    }
}
