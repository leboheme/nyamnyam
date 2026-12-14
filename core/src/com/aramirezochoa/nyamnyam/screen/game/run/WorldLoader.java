package com.aramirezochoa.nyamnyam.screen.game.run;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.utils.Json;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Loads all room definitions from a single compiled world asset. */
final class WorldLoader {
    private static final String WORLD_DIRECTORY = "data/worlds";

    List<String> listNames() {
        List<String> names = new ArrayList<>();
        for (FileHandle file : Gdx.files.internal(WORLD_DIRECTORY).list(".json")) {
            if (!file.isDirectory()) names.add(file.nameWithoutExtension());
        }
        Collections.sort(names);
        return names;
    }

    WorldConfig load(String name) {
        if (name == null || !name.matches("[A-Za-z0-9][A-Za-z0-9_-]*")) {
            throw new IllegalArgumentException("Invalid world name: " + name);
        }
        WorldConfig config = new Json().fromJson(WorldConfig.class,
                Gdx.files.internal(WORLD_DIRECTORY + "/" + name + ".json"));
        if (!"nyam-world".equals(config.format) || config.version != 2 || config.theme == null
                || config.rooms == null || config.rooms.isEmpty()) {
            throw new IllegalArgumentException("Invalid or empty world: " + name);
        }
        if (config.previewRoom != null && (config.rooms.size() != 1 || !config.rooms.containsKey(config.previewRoom)))
            throw new IllegalArgumentException("Preview world must contain only its selected room");
        for (String path : config.rooms.keySet()) {
            if (path == null || !path.matches("[A-Za-z0-9][A-Za-z0-9_-]*(/[A-Za-z0-9][A-Za-z0-9_-]*)*")
                    || config.rooms.get(path) == null) {
                throw new IllegalArgumentException("Invalid room in world " + name + ": " + path);
            }
        }
        return config;
    }
}
