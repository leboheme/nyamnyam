package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.aramirezochoa.nyamnyam.screen.game.room.CollisionWorld;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomInstance;
import com.aramirezochoa.nyamnyam.screen.game.room.terrain.RoomPlatformMap;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.PlayerInput;

/** Room-local simulation services scoped to the game thread. */
public final class RuntimeExecutionContext {
    private static RuntimeExecutionContext current;

    private final RoomInstance room;
    private final CollisionWorld terrain;
    private final RoomPlatformMap platforms;
    private final RuntimeWorld world;
    private final RuntimeCombatSystem combat;
    private final RuntimeActor player;
    private final PlayerInput playerInput;

    public RuntimeExecutionContext(RoomInstance room, CollisionWorld terrain, RoomPlatformMap platforms, RuntimeWorld world,
                                   RuntimeCombatSystem combat, RuntimeActor player, PlayerInput playerInput) {
        this.room = room;
        this.terrain = terrain;
        this.platforms = platforms;
        this.world = world;
        this.combat = combat;
        this.player = player;
        this.playerInput = playerInput;
    }

    public static RoomInstance currentRoom() { return requireCurrent().room; }
    public static CollisionWorld currentTerrain() { return requireCurrent().terrain; }
    public static RoomPlatformMap currentPlatforms() { return requireCurrent().platforms; }
    public static RuntimeWorld currentWorld() { return requireCurrent().world; }
    public static RuntimeCombatSystem currentCombat() { return requireCurrent().combat; }
    /** Returns the room's player actor, including while its collision is suspended. */
    public static RuntimeActor currentPlayer() { return requireCurrent().player; }

    public static PlayerInput currentPlayerInput() { return requireCurrent().playerInput; }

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
