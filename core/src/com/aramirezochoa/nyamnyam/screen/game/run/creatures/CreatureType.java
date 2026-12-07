package com.aramirezochoa.nyamnyam.screen.game.run.creatures;

import com.aramirezochoa.nyamnyam.Constant;
import com.aramirezochoa.nyamnyam.screen.game.run.EnemyDropConfig;
import com.aramirezochoa.nyamnyam.screen.game.run.RoomRole;
import com.badlogic.gdx.math.Vector2;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.BIG_WALKER_SPEED;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.DUMMY_PATROL_SPEED;

/** Immutable species attributes shared by creature actors. */
public enum CreatureType {
    WALKER(16, 16, CreatureSize.SMALL, RoomRole.ENEMY, Constant.ENEMY_WALK_VELOCITY, 6),
    WALKER_B(16, 16, CreatureSize.SMALL, RoomRole.ENEMY, Constant.ENEMY_WALK_VELOCITY, 12),
    WALKER_X(16, 16, CreatureSize.SMALL, RoomRole.ENEMY, Constant.ENEMY_WALK_VELOCITY, 12),
    HOPPER(24, 28, CreatureSize.SMALL, RoomRole.ENEMY, Constant.ENEMY_WALK_VELOCITY, 6),
    TURNER(16, 16, CreatureSize.SMALL, RoomRole.ENEMY, Constant.ENEMY_WALK_VELOCITY, 6),
    BIG_WALKER(32, 32, CreatureSize.LARGE, RoomRole.ENEMY, BIG_WALKER_SPEED, 12),
    DUMMY(Constant.TILE_SIZE, 3 * Constant.TILE_SIZE, CreatureSize.MEDIUM, RoomRole.PREY, DUMMY_PATROL_SPEED, 12);

    private final int width, height;
    private final CreatureSize size;
    private final RoomRole roomRole;
    private final float walkSpeed;
    private final int resistance;

    CreatureType(int width, int height, CreatureSize size, RoomRole roomRole, float walkSpeed, int resistance) {
        this.width = width;
        this.height = height;
        this.size = size;
        this.roomRole = roomRole;
        this.walkSpeed = walkSpeed;
        this.resistance = resistance;
    }

    public Vector2 getDimension() { return new Vector2(width, height); }
    public CreatureSize getSize() { return size; }
    public RoomRole getRoomRole() { return roomRole; }
    public int getResistance() { return resistance; }
    public float getWalkSpeed() { return walkSpeed; }
    public EnemyDropConfig.Profile getDropProfile() { return EnemyDropConfig.DEFAULT; }

}
