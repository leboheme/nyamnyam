package com.aramirezochoa.nyamnyam.screen.game.room;

import com.aramirezochoa.nyamnyam.screen.game.core.entity.avatar.types.DirectionType;
import com.aramirezochoa.nyamnyam.screen.game.run.creature.CreatureType;

/** Enemy position uses interior tile coordinates with the origin at the bottom-left. */
public class EnemySpawnConfig {
    public CreatureType type;
    public int x;
    public int y;
    public DirectionType facing = DirectionType.RIGHT;

    public EnemySpawnConfig() {
    }
}
