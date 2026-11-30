package com.aramirezochoa.nyamnyam.screen.game.run;

import com.aramirezochoa.nyamnyam.screen.game.room.RoomAppearance;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomInstance;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomLoader;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomMaterial;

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

    /** Fixed two-cell experiment; the generated world's selection algorithm remains unchanged. */
    public FloorState createSplitPreview() {
        FloorState floor = new FloorState();
        for (int x = 0; x < 2; x++) {
            RoomInstance lower = roomLoader.load("data/rooms/experiments/lower.json");
            RoomInstance upper = roomLoader.load("data/rooms/experiments/upper.json");
            lower.setAppearance(RoomMaterial.FLOOR, RoomAppearance.STATIC_TILES);
            upper.setAppearance(RoomMaterial.FLOOR, RoomAppearance.STATIC_TILES);
            floor.addRoom("experiments/split", lower, x, 0);
            floor.getRooms().peek().addUpperArea(upper);
        }
        floor.connectAreas(0, 0, "E0", 1, 0, "W0");
        floor.connectAreas(0, 1, "E0", 1, 1, "W0");
        return floor;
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
