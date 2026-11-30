package com.aramirezochoa.nyamnyam.screen.game.run;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.utils.Json;

/** Loads all area definitions from a single compiled world asset. */
final class WorldLoader {
    WorldConfig load(String name) {
        if (name == null || !name.matches("[A-Za-z0-9][A-Za-z0-9_-]*")) {
            throw new IllegalArgumentException("Invalid world name: " + name);
        }
        WorldConfig config = new Json().fromJson(WorldConfig.class,
                Gdx.files.internal("data/worlds/" + name + ".json"));
        if (!"nyam-world".equals(config.format) || config.version != 1 || config.theme == null
                || config.areas == null || config.areas.isEmpty()) {
            throw new IllegalArgumentException("Invalid or empty world: " + name);
        }
        for (String area : config.areas.keySet()) {
            if (area == null || !area.matches("[A-Za-z0-9][A-Za-z0-9_-]*(/[A-Za-z0-9][A-Za-z0-9_-]*)*")
                    || config.areas.get(area) == null) {
                throw new IllegalArgumentException("Invalid area in world " + name + ": " + area);
            }
        }
        return config;
    }
}
