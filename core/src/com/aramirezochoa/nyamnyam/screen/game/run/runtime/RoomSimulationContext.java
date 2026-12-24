package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.aramirezochoa.nyamnyam.screen.game.room.CollisionWorld;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomInstance;
import com.aramirezochoa.nyamnyam.screen.game.room.OpenTileGraph;
import com.aramirezochoa.nyamnyam.screen.game.room.terrain.RoomPlatformMap;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.PlayerInput;
import com.aramirezochoa.nyamnyam.screen.game.run.ai.AirNavigation;

/** Room-local simulation services scoped to the game thread. */
public final class RoomSimulationContext {
    private static RoomSimulationContext current;

    private final RoomInstance room;
    private final CollisionWorld terrain;
    private final RoomPlatformMap platforms;
    private final OpenTileGraph openTiles;
    private final AirNavigation airNavigation;
    private final ActorWorld world;
    private final CombatSystem combat;
    private final Actor player;
    private final PlayerInput playerInput;

    public RoomSimulationContext(RoomInstance room, CollisionWorld terrain, RoomPlatformMap platforms, ActorWorld world,
                                   CombatSystem combat, Actor player, PlayerInput playerInput) {
        this.room = room;
        this.terrain = terrain;
        this.platforms = platforms;
        this.openTiles = new OpenTileGraph(terrain);
        this.airNavigation = new AirNavigation(terrain, openTiles);
        this.world = world;
        this.combat = combat;
        this.player = player;
        this.playerInput = playerInput;
    }

    public AirNavigation getAirNavigation() { return airNavigation; }

    public static RoomInstance currentRoom() { return requireCurrent().room; }
    public static CollisionWorld currentTerrain() { return requireCurrent().terrain; }
    public static RoomPlatformMap currentPlatforms() { return requireCurrent().platforms; }
    public static AirNavigation currentAirNavigation() { return requireCurrent().airNavigation; }
    public static OpenTileGraph currentOpenTiles() { return requireCurrent().openTiles; }
    public static ActorWorld currentWorld() { return requireCurrent().world; }
    public static CombatSystem currentCombat() { return requireCurrent().combat; }
    /** Returns the room's player actor, including while its collision is suspended. */
    public static Actor currentPlayer() { return requireCurrent().player; }

    public static PlayerInput currentPlayerInput() { return requireCurrent().playerInput; }

    public void runInRoom(Runnable simulation) {
        RoomSimulationContext previous = current;
        current = this;
        try {
            simulation.run();
        } finally {
            current = previous;
        }
    }

    private static RoomSimulationContext requireCurrent() {
        if (current == null) throw new IllegalStateException("No room is being simulated");
        return current;
    }
}
