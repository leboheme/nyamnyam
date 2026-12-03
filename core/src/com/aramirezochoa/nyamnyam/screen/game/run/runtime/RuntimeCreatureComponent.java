package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.aramirezochoa.nyamnyam.screen.game.run.EnemyDropConfig;
import com.aramirezochoa.nyamnyam.screen.game.run.RoomRole;
import com.aramirezochoa.nyamnyam.screen.game.run.creature.CreatureSize;
import com.aramirezochoa.nyamnyam.screen.game.run.creature.CreatureType;

/** Creature identity and authored properties attached to a runtime actor. */
public final class RuntimeCreatureComponent implements RuntimeComponent {
    private final CreatureType type;
    private RuntimeActor actor;

    public RuntimeCreatureComponent(CreatureType type) {
        if (type == null) throw new IllegalArgumentException("Creature type is required");
        this.type = type;
    }

    @Override public void init(RuntimeActor actor) { this.actor = actor; }
    @Override public void dispose() { actor = null; }

    public RuntimeActor getActor() { return actor; }
    public CreatureType getType() { return type; }
    public CreatureSize getSize() { return type.getSize(); }
    public RoomRole getRoomRole() { return type.getRoomRole(); }
    public EnemyDropConfig.Profile getDropProfile() { return type.getDropProfile(); }
}
