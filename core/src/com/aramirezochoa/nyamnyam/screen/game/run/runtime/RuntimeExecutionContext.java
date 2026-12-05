package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.aramirezochoa.nyamnyam.screen.game.room.CollisionWorld;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomInstance;

/** Room-local simulation services scoped to the game thread. */
public final class RuntimeExecutionContext {
    private static RuntimeExecutionContext current;

    private final RoomInstance room;
    private final CollisionWorld terrain;
    private final RuntimeWorld world;
    private final RuntimeCombatSystem combat;

    public RuntimeExecutionContext(RoomInstance room, CollisionWorld terrain, RuntimeWorld world,
                                   RuntimeCombatSystem combat) {
        this.room = room;
        this.terrain = terrain;
        this.world = world;
        this.combat = combat;
    }

    public static RoomInstance currentRoom() { return requireCurrent().room; }
    public static CollisionWorld currentTerrain() { return requireCurrent().terrain; }
    public static RuntimeWorld currentWorld() { return requireCurrent().world; }
    public static RuntimeCombatSystem currentCombat() { return requireCurrent().combat; }

    public void runInRoom(Runnable simulation) {
        RuntimeExecutionContext previous = current;
        current = this;
        try {
            simulation.run();
        } finally {
            current = previous;
        }
    }

    private static RuntimeExecutionContext requireCurrent() {
        if (current == null) throw new IllegalStateException("No room is being simulated");
        return current;
    }
}
