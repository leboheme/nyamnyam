package com.aramirezochoa.nyamnyam.screen.game.run.creatures;

import com.aramirezochoa.nyamnyam.Constant;
import com.aramirezochoa.nyamnyam.screen.game.run.EnemyDropConfig;
import com.aramirezochoa.nyamnyam.screen.game.run.RoomRole;
import com.badlogic.gdx.math.Vector2;

/** Immutable species attributes shared by creature actors. */
public enum CreatureType {
    WALKER(16, 16, CreatureSize.SMALL, RoomRole.ENEMY, Constant.ENEMY_WALK_VELOCITY),
    TURNER(16, 16, CreatureSize.SMALL, RoomRole.ENEMY, Constant.ENEMY_WALK_VELOCITY),
    DUMMY(Constant.TILE_SIZE, 3 * Constant.TILE_SIZE, CreatureSize.MEDIUM, RoomRole.PREY, 0);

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

    public Vector2 getDimension() { return new Vector2(width, height); }
    public CreatureSize getSize() { return size; }
    public RoomRole getRoomRole() { return roomRole; }
    public float getWalkSpeed() { return walkSpeed; }
    public EnemyDropConfig.Profile getDropProfile() { return EnemyDropConfig.DEFAULT; }

}
