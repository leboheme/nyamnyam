package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.aramirezochoa.nyamnyam.screen.game.room.RoomInstance;

/** The room being simulated on the game thread. */
public final class RuntimeExecutionContext {
    private static RoomInstance currentRoom;

    private RuntimeExecutionContext() { }

    public static RoomInstance currentRoom() {
        if (currentRoom == null) throw new IllegalStateException("No room is being simulated");
        return currentRoom;
    }

    public static void runInRoom(RoomInstance room, Runnable simulation) {
        RoomInstance previous = currentRoom;
        currentRoom = room;
        try {
            simulation.run();
        } finally {
            currentRoom = previous;
        }
    }
}
