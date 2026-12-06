package com.aramirezochoa.nyamnyam.screen.game.run.creatures;

import com.aramirezochoa.nyamnyam.screen.game.run.EnemyDropConfig;
import com.aramirezochoa.nyamnyam.screen.game.run.RoomRole;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeComponent;

/** Creature identity and authored properties attached to a runtime actor. */
public final class RuntimeCreatureComponent implements RuntimeComponent {
    private final CreatureType type;
    private final int layoutSpawnIndex;
    private float walkSpeed;

    public RuntimeCreatureComponent(CreatureType type, int layoutSpawnIndex) {
        if (type == null) throw new IllegalArgumentException("Creature type is required");
        this.type = type;
        this.layoutSpawnIndex = layoutSpawnIndex;
        this.walkSpeed = type.getWalkSpeed();
    }

    public float getWalkSpeed() { return walkSpeed; }

    /** Updates the effective speed from the species baseline when a modifier changes. */
    public void setWalkSpeedFactor(float factor) {
        walkSpeed = type.getWalkSpeed() * factor;
    }

    public int getLayoutSpawnIndex() { return layoutSpawnIndex; }
    public CreatureType getType() { return type; }
    public CreatureSize getSize() { return type.getSize(); }
    public RoomRole getRoomRole() { return type.getRoomRole(); }
    public EnemyDropConfig.Profile getDropProfile() { return type.getDropProfile(); }
}
