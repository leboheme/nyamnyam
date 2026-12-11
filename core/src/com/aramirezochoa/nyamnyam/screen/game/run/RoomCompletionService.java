package com.aramirezochoa.nyamnyam.screen.game.run;

import com.aramirezochoa.nyamnyam.screen.game.room.RoomInstance;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.ActorWorld;

/** Records resolved room combat independently of UI, rewards and future room access rules. */
public class RoomCompletionService {
    private final RoomInstance room;
    private final ActorWorld world;

    public RoomCompletionService(RoomInstance room, ActorWorld world) {
        this.room = room;
        this.world = world;
    }

    public void update() {
        if (!room.isCombatCleared() && !world.hasUnresolvedCombat()) {
            room.markCombatCleared();
        }
    }
}
