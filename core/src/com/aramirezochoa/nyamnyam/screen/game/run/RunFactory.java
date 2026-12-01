package com.aramirezochoa.nyamnyam.screen.game.run;

import com.aramirezochoa.nyamnyam.screen.game.room.RoomAppearance;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomInstance;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomLoader;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomMaterial;

/** Creates the single-room comparison flow or seeded floors. */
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

        room.setAppearance(RoomMaterial.SOLID, RoomAppearance.STATIC_TILES);
        FloorState floor = new FloorState();
        floor.addRoom(room);
        runState.addFloor(floor);
        return true;
    }

    /** Loads a generated composition floor into the run state. */
    public void populateGenerated(RunState runState, long seed) {
        FloorState floor = createGeneratedFloor(seed);
        runState.setCurrentRoom(null);
        runState.addFloor(floor);
    }

    public FloorState createGeneratedFloor(long seed, String worldName) {
        WorldConfig world = new WorldLoader().load(worldName);
        return new RoomGenerator(roomLoader, world).generate(seed);
    }

    public FloorState createGeneratedFloor(long seed) {
        return createGeneratedFloor(seed, "world_01");
    }
}
