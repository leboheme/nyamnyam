package com.aramirezochoa.nyamnyam.screen.game.run;

import com.aramirezochoa.nyamnyam.screen.game.room.RoomAppearance;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomInstance;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomLoader;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomMaterial;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.utils.Json;

/** Creates either the existing single-room JSON run or a seeded navigation area. */
public class RunFactory {

    private final RoomLoader roomLoader;

    public RunFactory(RoomLoader roomLoader) {
        this.roomLoader = roomLoader;
    }

    public boolean populate(RunState runState, String roomPath) {
        runState.setCurrentRoom(null);
        RoomInstance room = roomLoader.loadIfPresent(roomPath);
        if (room == null) {
            return false;
        }

        room.setAppearance(RoomMaterial.FLOOR, RoomAppearance.STATIC_TILES);
        FloorState floor = new FloorState();
        floor.addRoom(room);
        runState.addFloor(floor);
        return true;
    }

    /** Fixed content review: compare both populations of each geometry without random selection. */
    public FloorState createSplitPreview() {
        FloorState floor = new FloorState();
        String[] compositions = {"world_01/steps_alcove", "world_01/terraces_separate",
                "world_01/shelves_islands_0", "world_01/gallery_0", "world_01/steps_pockets_0",
                "world_01/shelves_islands_1", "world_01/steps_pockets_1"};
        for (int x = 0; x < compositions.length; x++) {
            addComposition(floor, compositions[x], x, 0, RoomAppearance.STATIC_TILES);
        }
        addComposition(floor, "world_01/gallery_1", 3, 1, RoomAppearance.STATIC_TILES);
        // The optional upper area has no doors; only the lower area joins the map.
        floor.connectAreas(0, 0, "E0", 1, 0, "W0");
        // Terraces has no internal portal: reach its other half via shelves/islands.
        floor.connectAreas(1, 0, "E0", 2, 0, "W0");
        floor.connectAreas(1, 1, "E0", 2, 1, "W0");
        // Review route uses corresponding heights; links can still name any destination slot.
        floor.connectAreas(2, 0, "E0", 3, 0, "W0");
        floor.connectAreas(2, 1, "E0", 3, 0, "W1");
        floor.connectAreas(3, 0, "E0", 4, 0, "W0");
        floor.connectAreas(3, 0, "E1", 4, 1, "W0");
        for (int x = 4; x < 6; x++) {
            floor.connectAreas(x, 0, "E0", x + 1, 0, "W0");
            floor.connectAreas(x, 1, "E0", x + 1, 1, "W0");
        }
        floor.connectAreas(3, 0, "N0", 7, 0, "S0");
        FloorConnectivityValidator.validate(floor, floor.getCurrentRoomIndex(), 0);
        return floor;
    }

    private void addComposition(FloorState floor, String name, int moduleX, int moduleY, RoomAppearance theme) {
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
            int expectedHeight = rooms.length == 1 ? 23 : 11;
            if (room.getWidth() != 18 || room.getHeight() != expectedHeight
                    || i > 0 && room.getTileSize() != rooms[0].getTileSize()) {
                throw new IllegalArgumentException("Composition requires 18x" + expectedHeight + " pieces: " + name);
            }
            room.setAppearance(RoomMaterial.FLOOR, theme);
            rooms[i] = room;
        }
        if (rooms.length == 2 && rooms[0].getPortals().size == 1 && rooms[1].getPortals().size == 1
                && rooms[0].getPortals().first().getLength() != rooms[1].getPortals().first().getLength()) {
            throw new IllegalArgumentException("Composition portal mouths must have equal lengths: " + name);
        }
        floor.addRoom(name, rooms[0], moduleX, moduleY);
        if (rooms.length == 2) floor.getRooms().peek().addUpperArea(rooms[1]);
    }

    /** Builds data for a navigation area without changing the active single-room game flow. */
    public void populateGenerated(RunState runState, long seed) {
        FloorState floor = createGeneratedFloor(seed);
        runState.setCurrentRoom(null);
        runState.addFloor(floor);
    }

    public FloorState createGeneratedFloor(long seed, String worldName) {
        WorldConfig world = new WorldLoader().load(worldName);
        return new AreaGenerator(roomLoader, world).generate(seed);
    }

    public FloorState createGeneratedFloor(long seed) {
        return createGeneratedFloor(seed, "world_01");
    }
}
