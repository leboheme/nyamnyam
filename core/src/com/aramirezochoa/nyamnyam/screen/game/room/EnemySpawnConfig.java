package com.aramirezochoa.nyamnyam.screen.game.room;

import com.aramirezochoa.nyamnyam.screen.game.run.actor.DirectionType;
import com.aramirezochoa.nyamnyam.screen.game.run.creatures.CreatureType;

/** Enemy position uses interior tile coordinates with the origin at the bottom-left. */
public class EnemySpawnConfig {
    public CreatureType type;
    public float x;
    public float y;
    public DirectionType facing = DirectionType.RIGHT;

    public EnemySpawnConfig() {
    }
}
