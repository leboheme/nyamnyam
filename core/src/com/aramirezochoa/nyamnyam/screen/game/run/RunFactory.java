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

    public FloorState createGeneratedFloor(long seed, String areaName) {
        AreaConfig area = new AreaLoader().load(areaName);
        FloorState floor = new RoomGenerator(roomLoader, area).generate(seed);
        floor.setEnvironment(AreaDefinition.environmentFor(areaName));
        return floor;
    }

    public FloorState createGeneratedFloor(long seed) {
        return createGeneratedFloor(seed, "the_lobby");
    }

    public FloorState createDebugFloor(String query) {
        AreaLoader loader = new AreaLoader();
        Map<String, DebugRoom> matches = new TreeMap<>();
        for (String areaName : loader.listNames()) {
            AreaConfig area = loader.load(areaName);
            for (Map.Entry<String, RoomConfig> entry : area.rooms.entrySet()) {
                String path = entry.getKey();
                String name = path.substring(path.lastIndexOf('/') + 1);
                String qualifiedPath = areaName + "/" + path;
                if (query.equals(name) || query.equals(path) || query.equals(qualifiedPath)) {
                    matches.put(qualifiedPath, new DebugRoom(entry.getValue(), area.theme,
                            AreaDefinition.environmentFor(areaName)));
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
