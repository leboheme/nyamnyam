package com.aramirezochoa.nyamnyam.screen.game.run;

import com.aramirezochoa.nyamnyam.screen.game.room.RoomLoader;

/** Creates seeded floors. */
public class RunFactory {

    private final RoomLoader roomLoader;

    public RunFactory(RoomLoader roomLoader) {
        this.roomLoader = roomLoader;
    }

    public FloorState createGeneratedFloor(long seed, String worldName) {
        WorldConfig world = new WorldLoader().load(worldName);
        return new RoomGenerator(roomLoader, world).generate(seed);
    }

    public FloorState createGeneratedFloor(long seed) {
        return createGeneratedFloor(seed, "world_01");
    }
}
