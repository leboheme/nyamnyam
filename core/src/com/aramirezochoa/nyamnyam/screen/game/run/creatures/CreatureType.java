package com.aramirezochoa.nyamnyam.screen.game.run.creatures;

import com.aramirezochoa.nyamnyam.screen.game.run.EnemyDropConfig;
import com.aramirezochoa.nyamnyam.screen.game.run.RoomRole;
import com.badlogic.gdx.math.Vector2;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.BANQUI_HOP_HORIZONTAL_SPEED;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.BOOF_WALK_SPEED;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.DUMMY_PATROL_SPEED;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.HOPPER_WALK_SPEED;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.FOLL_WALK_SPEED;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.FLY_GREEN_SPEED;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.FLY_HOVER_SPEED;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.MOSQUITO_ORBIT_SPEED;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.WALKER_WALK_SPEED;

/** Immutable species attributes shared by creature actors. */
public enum CreatureType {
    WALKER(0.46875f, 0.46875f, CreatureSize.SMALL, RoomRole.ENEMY, WALKER_WALK_SPEED, 6),
    WALKER_B(0.46875f, 0.46875f, CreatureSize.SMALL, RoomRole.ENEMY, WALKER_WALK_SPEED, 12),
    WALKER_X(0.46875f, 0.46875f, CreatureSize.SMALL, RoomRole.ENEMY, WALKER_WALK_SPEED, 12),
    HOPPER(0.625f, 0.703125f, CreatureSize.SMALL, RoomRole.ENEMY, HOPPER_WALK_SPEED, 6),
    BOOF(0.40625f, 0.78125f, CreatureSize.SMALL, RoomRole.ENEMY, BOOF_WALK_SPEED, 9),
    DUMMY(0.5f, 1.5f, CreatureSize.MEDIUM, RoomRole.PREY, DUMMY_PATROL_SPEED, 12),
    BANQUI(0.5625f, 0.65625f, CreatureSize.SMALL, RoomRole.ENEMY, BANQUI_HOP_HORIZONTAL_SPEED, 6),
    FOLL(0.75f, 1f, CreatureSize.SMALL, RoomRole.ENEMY, FOLL_WALK_SPEED, 9),
    FLY_BLACK(0.1875f, 0.1875f, CreatureSize.SMALL, RoomRole.ENEMY, FLY_HOVER_SPEED, 3),
    FLY_GREEN(0.1875f, 0.1875f, CreatureSize.SMALL, RoomRole.ENEMY, FLY_GREEN_SPEED, 3),
    FLY_RED(0.1875f, 0.1875f, CreatureSize.SMALL, RoomRole.ENEMY, MOSQUITO_ORBIT_SPEED, 3);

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
