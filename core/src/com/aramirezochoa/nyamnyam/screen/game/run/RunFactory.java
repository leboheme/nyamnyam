package com.aramirezochoa.nyamnyam.screen.game.run;

import com.aramirezochoa.nyamnyam.screen.game.room.RoomAppearance;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomInstance;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomLoader;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomMaterial;

/** Creates the single-room comparison flow or fixed/seeded room-composition floors. */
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
        floor.addPlacement(new RoomCompositionLoader(roomLoader).load(name, moduleX, moduleY, theme));
    }

    /** Loads a generated composition floor into the run state. */
    public void populateGenerated(RunState runState, long seed) {
        FloorState floor = createGeneratedFloor(seed);
        runState.setCurrentRoom(null);
        runState.addFloor(floor);
    }

    public FloorState createGeneratedFloor(long seed, String worldName) {
        WorldConfig world = new WorldLoader().load(worldName);
        return new RoomGenerator(new RoomCompositionLoader(roomLoader), world).generate(seed);
    }

    public FloorState createGeneratedFloor(long seed) {
        return createGeneratedFloor(seed, "world_01");
    }
}
