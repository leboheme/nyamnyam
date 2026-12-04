package com.aramirezochoa.nyamnyam.screen.game.room;

import com.badlogic.gdx.utils.Array;

/** Selected runtime content arrangement for a room. */
public class RoomLayout {
    private final String name;
    private final Array<RoomEnemySpawn> enemies = new Array<RoomEnemySpawn>();

    public RoomLayout(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }

    public void addEnemy(RoomEnemySpawn enemy) {
        enemies.add(enemy);
    }

    public Array<RoomEnemySpawn> getEnemies() {
        return enemies;
    }

}
