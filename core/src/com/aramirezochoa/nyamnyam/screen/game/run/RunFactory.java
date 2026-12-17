package com.aramirezochoa.nyamnyam.screen.game.run;

import com.aramirezochoa.nyamnyam.i18n.LanguageManager;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomAppearance;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomConfig;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomInstance;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomLoader;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomMaterial;

import java.util.Map;
import java.util.TreeMap;

/** Creates seeded floors and standalone debug rooms. */
public class RunFactory {

    private final RoomLoader roomLoader;

    public RunFactory(RoomLoader roomLoader) {
        this.roomLoader = roomLoader;
    }

    public FloorState createGeneratedFloor(long seed, String worldName) {
        WorldConfig world = new WorldLoader().load(worldName);
        FloorState floor = new RoomGenerator(roomLoader, world).generate(seed);
        floor.setEnvironment(WorldDefinition.environmentFor(worldName));
        return floor;
    }

    public FloorState createGeneratedFloor(long seed) {
        return createGeneratedFloor(seed, "world_01");
    }

    public FloorState createDebugFloor(String query) {
        WorldLoader loader = new WorldLoader();
        Map<String, DebugRoom> matches = new TreeMap<>();
        for (String worldName : loader.listNames()) {
            WorldConfig world = loader.load(worldName);
            for (Map.Entry<String, RoomConfig> entry : world.rooms.entrySet()) {
                String path = entry.getKey();
                String name = path.substring(path.lastIndexOf('/') + 1);
                String qualifiedPath = worldName + "/" + path;
                if (query.equals(name) || query.equals(path) || query.equals(qualifiedPath)) {
                    matches.put(qualifiedPath, new DebugRoom(entry.getValue(), world.theme,
                            WorldDefinition.environmentFor(worldName)));
                }
            }
        }
        if (matches.isEmpty()) {
            throw new IllegalArgumentException(LanguageManager.INSTANCE.getString("debugRoomNotFound", query));
        }
        if (matches.size() > 1) {
            throw new IllegalArgumentException(LanguageManager.INSTANCE.getString("debugRoomAmbiguous", query,
                    String.join(", ", matches.keySet())));
        }
        Map.Entry<String, DebugRoom> match = matches.entrySet().iterator().next();
        String path = match.getKey();
        DebugRoom definition = match.getValue();
        RoomInstance room = roomLoader.create(definition.config(), path, null);
        room.setAppearance(RoomMaterial.SOLID, definition.theme());
        FloorState floor = new FloorState();
        floor.setEnvironment(definition.environment());
        floor.addRoom(path, room, 0, 0);
        return floor;
    }

    private record DebugRoom(RoomConfig config, RoomAppearance theme, EnvironmentTheme environment) { }
}
