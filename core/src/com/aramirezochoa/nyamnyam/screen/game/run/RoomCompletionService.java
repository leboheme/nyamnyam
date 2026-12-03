package com.aramirezochoa.nyamnyam.screen.game.run;

import com.aramirezochoa.nyamnyam.screen.game.core.EntityWorld;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomInstance;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeWorld;

/** Records resolved room combat independently of UI, rewards and future room access rules. */
public class RoomCompletionService {
    private final RoomInstance room;
    private final EntityWorld entityWorld;
    private final RunCombatService combatService;
    private final RuntimeWorld runtimeWorld;

    public RoomCompletionService(RoomInstance room, EntityWorld entityWorld, RunCombatService combatService,
                                 RuntimeWorld runtimeWorld) {
        this.room = room;
        this.entityWorld = entityWorld;
        this.combatService = combatService;
        this.runtimeWorld = runtimeWorld;
    }

    public void update() {
        if (!room.isCombatCleared() && !entityWorld.hasUnresolvedEnemies()
                && !runtimeWorld.hasUnresolvedCombat()
                && !combatService.hasUnresolvedDefeatedEnemies()) {
            room.markCombatCleared();
        }
    }
}
