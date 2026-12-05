package com.aramirezochoa.nyamnyam.screen.game.run.creatures;

import com.aramirezochoa.nyamnyam.Constant;
import com.aramirezochoa.nyamnyam.screen.game.run.EnemyDropConfig;
import com.aramirezochoa.nyamnyam.screen.game.run.RoomRole;
import com.badlogic.gdx.math.Vector2;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.DUMMY_PATROL_SPEED;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.STANDARD_STUN_SECONDS;

/** Immutable species attributes shared by creature actors. */
public enum CreatureType {
    WALKER(16, 16, CreatureSize.SMALL, RoomRole.ENEMY, Constant.ENEMY_WALK_VELOCITY, 2, 2, STANDARD_STUN_SECONDS),
    TURNER(16, 16, CreatureSize.SMALL, RoomRole.ENEMY, Constant.ENEMY_WALK_VELOCITY, 4, 2, STANDARD_STUN_SECONDS),
    DUMMY(Constant.TILE_SIZE, 3 * Constant.TILE_SIZE, CreatureSize.MEDIUM, RoomRole.PREY, DUMMY_PATROL_SPEED, 0, 5, STANDARD_STUN_SECONDS);

    private final int width, height;
    private final CreatureSize size;
    private final RoomRole roomRole;
    private final float walkSpeed;
    private final int healthHalves;
    private final int stunThreshold;
    private final float stunSeconds;

    CreatureType(int width, int height, CreatureSize size, RoomRole roomRole, float walkSpeed, int healthHalves, int stunThreshold, float stunSeconds) {
        this.width = width;
        this.height = height;
        this.size = size;
        this.roomRole = roomRole;
        this.walkSpeed = walkSpeed;
        this.healthHalves = healthHalves;
        this.stunThreshold = stunThreshold;
        this.stunSeconds = stunSeconds;
    }

    public Vector2 getDimension() { return new Vector2(width, height); }
    public CreatureSize getSize() { return size; }
    public RoomRole getRoomRole() { return roomRole; }
    public float getStunSeconds() { return stunSeconds; }
    public int getStunThreshold() { return stunThreshold; }
    public int getHealthHalves() { return healthHalves; }
    public float getWalkSpeed() { return walkSpeed; }
    public EnemyDropConfig.Profile getDropProfile() { return EnemyDropConfig.DEFAULT; }

}
