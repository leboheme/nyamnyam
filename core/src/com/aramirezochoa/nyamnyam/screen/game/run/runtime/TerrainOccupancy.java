package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.aramirezochoa.nyamnyam.screen.game.room.RoomInstance;
import com.aramirezochoa.nyamnyam.screen.game.room.TileType;

/** Registers a fixed actor's terrain cell for its lifetime. */
public final class TerrainOccupancy implements ActorComponent {
    private final RoomInstance room;
    private final int column, row;
    private RoomInstance.TerrainRegistration registration;

    public TerrainOccupancy(RoomInstance room, int column, int row) {
        this.room = room;
        this.column = column;
        this.row = row;
    }

    @Override public void onSpawn(Actor actor) {
        registration = room.occupyCell(column, row, TileType.SOLID);
    }

    @Override public void dispose() {
        if (registration != null) registration.release();
        registration = null;
    }
}
