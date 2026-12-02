package com.aramirezochoa.nyamnyam.screen.game.run.creature;

import com.aramirezochoa.nyamnyam.Constant;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.EntityType;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.avatar.enemy.EnemyType;
import com.aramirezochoa.nyamnyam.screen.game.run.EnemyDropConfig;
import com.aramirezochoa.nyamnyam.screen.game.run.RoomRole;
import com.badlogic.gdx.math.Vector2;

/** Immutable species attributes; behavior state belongs to each Creature instance. */
public enum CreatureType implements EntityType {
    WALKER(16, 16, CreatureSize.SMALL, RoomRole.ENEMY, Constant.ENEMY_WALK_VELOCITY);

    private final int width, height;
    private final CreatureSize size;
    private final RoomRole roomRole;
    private final float walkSpeed;

    CreatureType(int width, int height, CreatureSize size, RoomRole roomRole, float walkSpeed) {
        this.width = width;
        this.height = height;
        this.size = size;
        this.roomRole = roomRole;
        this.walkSpeed = walkSpeed;
    }

    @Override public Vector2 getDimension() { return new Vector2(width, height); }
    public CreatureSize getSize() { return size; }
    public RoomRole getRoomRole() { return roomRole; }
    public float getWalkSpeed() { return walkSpeed; }
    public EnemyDropConfig.Profile getDropProfile() { return EnemyDropConfig.DEFAULT; }

    /** Bridge while authored JSON layouts still name the former EnemyType. */
    public static CreatureType fromAuthoredType(EnemyType type) {
        return type == EnemyType.WALKER ? WALKER : null;
    }

    public CreatureBehavior newBehavior() {
        switch (this) {
            case WALKER: return new WalkerInstinct();
            default: throw new IllegalStateException("No behavior for " + this);
        }
    }
}
