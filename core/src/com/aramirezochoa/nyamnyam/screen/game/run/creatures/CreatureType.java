package com.aramirezochoa.nyamnyam.screen.game.run.creatures;

import com.aramirezochoa.nyamnyam.Constant;
import com.aramirezochoa.nyamnyam.screen.game.run.EnemyDropConfig;
import com.aramirezochoa.nyamnyam.screen.game.run.RoomRole;
import com.badlogic.gdx.math.Vector2;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.BOOF_WALK_SPEED;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.DUMMY_PATROL_SPEED;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.NYAM_LOGICAL_WIDTH;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.NYAM_LOGICAL_HEIGHT;

/** Immutable species attributes shared by creature actors. */
public enum CreatureType {
    WALKER(NYAM_LOGICAL_WIDTH * 9f / 14f, NYAM_LOGICAL_HEIGHT * 9f / 14f, CreatureSize.SMALL, RoomRole.ENEMY, Constant.ENEMY_WALK_VELOCITY, 6),
    WALKER_B(NYAM_LOGICAL_WIDTH * 9f / 14f, NYAM_LOGICAL_HEIGHT * 9f / 14f, CreatureSize.SMALL, RoomRole.ENEMY, Constant.ENEMY_WALK_VELOCITY, 12),
    WALKER_X(NYAM_LOGICAL_WIDTH * 9f / 14f, NYAM_LOGICAL_HEIGHT * 9f / 14f, CreatureSize.SMALL, RoomRole.ENEMY, Constant.ENEMY_WALK_VELOCITY, 12),
    HOPPER(NYAM_LOGICAL_WIDTH, NYAM_LOGICAL_HEIGHT, CreatureSize.SMALL, RoomRole.ENEMY, Constant.ENEMY_WALK_VELOCITY, 6),
    BOOF(1f, 1f, CreatureSize.SMALL, RoomRole.ENEMY, BOOF_WALK_SPEED, 9),
    DUMMY(0.5f, 1.5f, CreatureSize.MEDIUM, RoomRole.PREY, DUMMY_PATROL_SPEED, 12);

    private final float width, height;
    private final CreatureSize size;
    private final RoomRole roomRole;
    private final float walkSpeed;
    private final float resistance;

    CreatureType(float width, float height, CreatureSize size, RoomRole roomRole, float walkSpeed, float resistance) {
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
    public float getResistance() { return resistance; }
    public float getWalkSpeed() { return walkSpeed; }
    public EnemyDropConfig.Profile getDropProfile() { return EnemyDropConfig.DEFAULT; }

}
