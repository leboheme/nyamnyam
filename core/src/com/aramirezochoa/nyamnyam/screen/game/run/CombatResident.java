package com.aramirezochoa.nyamnyam.screen.game.run;

import com.aramirezochoa.nyamnyam.screen.game.core.entity.avatar.Avatar;

/** A room resident whose body can take part in the current JSON soul cycle. */
public interface CombatResident {
    Avatar getBody();
    EnemyDropConfig.Profile getDropProfile();
    RoomRole getRoomRole();
    int getLayoutSpawnIndex();
    void separateSoul();
    void restoreSoul();
    void beginDefeatedFlight();
}
