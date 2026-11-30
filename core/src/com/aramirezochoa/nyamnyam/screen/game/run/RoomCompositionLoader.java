package com.aramirezochoa.nyamnyam.screen.game.run;

import com.aramirezochoa.nyamnyam.Constant;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomAppearance;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomInstance;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomLoader;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomMaterial;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.utils.Json;

/** Loads one screen composition, creating independent area state for every placement. */
final class RoomCompositionLoader {
    private final RoomLoader roomLoader;

    RoomCompositionLoader(RoomLoader roomLoader) { this.roomLoader = roomLoader; }

    PlacedRoom load(String name, int moduleX, int moduleY, RoomAppearance theme) {
        if (name == null || !name.matches("[A-Za-z0-9][A-Za-z0-9_-]*(/[A-Za-z0-9][A-Za-z0-9_-]*)*")) {
            throw new IllegalArgumentException("Invalid composition path: " + name);
        }
        RoomCompositionConfig config = new Json().fromJson(RoomCompositionConfig.class,
                Gdx.files.internal("data/room-compositions/" + name + ".json"));
        if (config.areas == null || config.areas.length < 1 || config.areas.length > 2) {
            throw new IllegalArgumentException("Composition requires one full area or two small areas: " + name);
        }
        RoomInstance[] rooms = new RoomInstance[config.areas.length];
        for (int i = 0; i < config.areas.length; i++) {
            RoomCompositionConfig.Area area = config.areas[i];
            String path = area == null ? null : area.piece;
            if (path == null || !path.matches("[A-Za-z0-9][A-Za-z0-9_-]*(/[A-Za-z0-9][A-Za-z0-9_-]*)*")) {
                throw new IllegalArgumentException("Invalid area path in composition " + name + ": " + path);
            }
            RoomInstance room = roomLoader.load("data/rooms/" + path + ".json", area.layout);
            validateArea(room, rooms.length == 1 ? 23 : 11, path);
            room.setAppearance(RoomMaterial.FLOOR, theme);
            rooms[i] = room;
        }
        if (rooms.length == 2 && rooms[0].getPortals().size == 1 && rooms[1].getPortals().size == 1
                && rooms[0].getPortals().first().getLength() != rooms[1].getPortals().first().getLength()) {
            throw new IllegalArgumentException("Composition portal mouths must have equal lengths: " + name);
        }
        PlacedRoom placement = new PlacedRoom(name, config.areas[0].piece, rooms[0], moduleX, moduleY);
        if (rooms.length == 2) placement.addUpperArea(config.areas[1].piece, rooms[1]);
        return placement;
    }
    static void validateArea(RoomInstance room, int expectedHeight, String path) {
        if (room.getWidth() != 18 || room.getHeight() != expectedHeight || room.getTileSize() != Constant.TILE_SIZE) {
            throw new IllegalArgumentException("Area requires 18x" + expectedHeight
                    + " cells with " + Constant.TILE_SIZE + "px tiles: " + path);
        }
        int mouths = room.getPortals().size;
        if (expectedHeight == 23 ? mouths != 0 && mouths != 2 : mouths > 1) {
            throw new IllegalArgumentException("Invalid portal count for area: " + path);
        }
    }

}
