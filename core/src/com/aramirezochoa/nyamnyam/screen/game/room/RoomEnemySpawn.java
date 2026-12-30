package com.aramirezochoa.nyamnyam.screen.game.room;

import com.aramirezochoa.nyamnyam.screen.game.run.actor.DirectionType;
import com.aramirezochoa.nyamnyam.screen.game.run.creatures.CreatureType;

/** Runtime copy of an enemy entry in the room's selected layout. */
public class RoomEnemySpawn {
    private final CreatureType type;
    private final float x;
    private final float y;
    private final DirectionType facing;

    public RoomEnemySpawn(CreatureType type, float x, float y, DirectionType facing) {
        this.type = type;
        this.x = x;
        this.y = y;
        this.facing = facing;
    }

    public CreatureType getType() { return type; }
    public float getX() { return x; }
    public float getY() { return y; }
    public DirectionType getFacing() { return facing; }
}
