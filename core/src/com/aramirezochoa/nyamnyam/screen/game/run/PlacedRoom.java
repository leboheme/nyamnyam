package com.aramirezochoa.nyamnyam.screen.game.run;

import com.aramirezochoa.nyamnyam.screen.game.room.RoomInstance;
import com.badlogic.gdx.utils.Array;
import java.util.Map;

/** Map placement containing one full area or two independently simulated small areas. */
public class PlacedRoom {
    private final String templatePath;
    private final int moduleX, moduleY;
    private final Array<PlacedArea> areas = new Array<PlacedArea>();

    PlacedRoom(String templatePath, RoomInstance room, int moduleX, int moduleY) {
        this(templatePath, null, room, moduleX, moduleY);
    }
    PlacedRoom(String templatePath, String piecePath, RoomInstance room, int moduleX, int moduleY) {
        this.templatePath = templatePath;
        this.moduleX = moduleX;
        this.moduleY = moduleY;
        areas.add(new PlacedArea(piecePath, room, 0));
    }
    void addUpperArea(String piecePath, RoomInstance room) {
        RoomInstance lower = getRoom();
        if (areas.size != 1 || lower.getWidth() != 18 || lower.getHeight() != 11
                || room.getWidth() != 18 || room.getHeight() != 11 || lower.getTileSize() != room.getTileSize()) {
            throw new IllegalArgumentException("Split composition requires two 18x11 areas with the same tile size");
        }
        areas.add(new PlacedArea(piecePath, room, 12 * room.getTileSize()));
    }
    /** A shared screen is connected internally only when both small pieces offer matching mouths. */
    public boolean hasInternalPortalConnection() {
        return areas.size == 2 && areas.get(0).getRoom().getPortals().size == 1
                && areas.get(1).getRoom().getPortals().size == 1
                && areas.get(0).getRoom().getPortals().first().getLength()
                == areas.get(1).getRoom().getPortals().first().getLength();
    }

    public Array<PlacedArea> getAreas() { return areas; }
    public String getTemplatePath() { return templatePath; }
    /** Primary geometry retained for the existing single-area map generator. */
    public RoomInstance getRoom() { return areas.first().getRoom(); }
    public int getModuleX() { return moduleX; }
    public int getModuleY() { return moduleY; }
    public Map<String, RoomLink> getLinks() { return areas.first().getLinks(); }
    public RoomLink getLink(String slot) { return areas.first().getLink(slot); }
    void link(String slot, RoomLink destination) { areas.first().link(slot, destination); }
}
