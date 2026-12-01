package com.aramirezochoa.nyamnyam.screen.game.room;

/** Exposed lateral faces of a surface tile. */
public enum RoomLedge {
    LEFT, RIGHT, BOTH;

    public boolean hasLeft() { return this != RIGHT; }
    public boolean hasRight() { return this != LEFT; }
}
