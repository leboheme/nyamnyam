package com.aramirezochoa.nyamnyam.screen.game.run;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.utils.Json;

/** Loads all room definitions from a single compiled world asset. */
final class WorldLoader {
    WorldConfig load(String name) {
        if (name == null || !name.matches("[A-Za-z0-9][A-Za-z0-9_-]*")) {
            throw new IllegalArgumentException("Invalid world name: " + name);
        }
        WorldConfig config = new Json().fromJson(WorldConfig.class,
                Gdx.files.internal("data/worlds/" + name + ".json"));
        if (!"nyam-world".equals(config.format) || config.version != 2 || config.theme == null
                || config.rooms == null || config.rooms.isEmpty()) {
            throw new IllegalArgumentException("Invalid or empty world: " + name);
        }
        for (String path : config.rooms.keySet()) {
            if (path == null || !path.matches("[A-Za-z0-9][A-Za-z0-9_-]*(/[A-Za-z0-9][A-Za-z0-9_-]*)*")
                    || config.rooms.get(path) == null) {
                throw new IllegalArgumentException("Invalid room in world " + name + ": " + path);
            }
        }
        return config;
    }
}
