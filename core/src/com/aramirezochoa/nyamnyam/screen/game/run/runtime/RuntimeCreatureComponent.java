package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.aramirezochoa.nyamnyam.screen.game.run.EnemyDropConfig;
import com.aramirezochoa.nyamnyam.screen.game.run.RoomRole;
import com.aramirezochoa.nyamnyam.screen.game.run.creature.CreatureSize;
import com.aramirezochoa.nyamnyam.screen.game.run.creature.CreatureType;

/** Creature identity and authored properties attached to a runtime actor. */
public final class RuntimeCreatureComponent implements RuntimeComponent {
    private final CreatureType type;
    private final int layoutSpawnIndex;

    public RuntimeCreatureComponent(CreatureType type, int layoutSpawnIndex) {
        if (type == null) throw new IllegalArgumentException("Creature type is required");
        this.type = type;
        this.layoutSpawnIndex = layoutSpawnIndex;
    }

    public int getLayoutSpawnIndex() { return layoutSpawnIndex; }
    public CreatureType getType() { return type; }
    public CreatureSize getSize() { return type.getSize(); }
    public RoomRole getRoomRole() { return type.getRoomRole(); }
    public EnemyDropConfig.Profile getDropProfile() { return type.getDropProfile(); }
}
