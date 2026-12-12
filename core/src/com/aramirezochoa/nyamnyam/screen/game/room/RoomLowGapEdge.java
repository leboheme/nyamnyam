package com.aramirezochoa.nyamnyam.screen.game.room;

/** Exposed lip of a half-tile passage, in room coordinates. */
public record RoomLowGapEdge(Side side, float lipX, float supportY) {
    public enum Side { LEFT, RIGHT }
}
