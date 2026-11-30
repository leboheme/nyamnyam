package com.aramirezochoa.nyamnyam.screen.game.run;

/** The other end of one active, bidirectional room connection. */
public class RoomLink {
    private final int roomIndex;
    private final String slot;
    private final int areaIndex;

    RoomLink(int roomIndex, String slot) {
        this(roomIndex, 0, slot);
    }

    RoomLink(int roomIndex, int areaIndex, String slot) {
        this.roomIndex = roomIndex;
        this.areaIndex = areaIndex;
        this.slot = slot;
    }

    public int getRoomIndex() { return roomIndex; }

    public int getAreaIndex() { return areaIndex; }

    public String getSlot() { return slot; }
}
