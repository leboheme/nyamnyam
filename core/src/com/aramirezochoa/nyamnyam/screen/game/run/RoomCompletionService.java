package com.aramirezochoa.nyamnyam.screen.game.run;

import com.aramirezochoa.nyamnyam.screen.game.room.RoomInstance;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeWorld;

/** Records resolved room combat independently of UI, rewards and future room access rules. */
public class RoomCompletionService {
    private final RoomInstance room;
    private final RuntimeWorld runtimeWorld;

    public RoomCompletionService(RoomInstance room, RuntimeWorld runtimeWorld) {
        this.room = room;
        this.runtimeWorld = runtimeWorld;
    }

    public void update() {
        if (!room.isCombatCleared() && !runtimeWorld.hasUnresolvedCombat()) {
            room.markCombatCleared();
        }
    }
}
