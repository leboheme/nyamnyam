package com.aramirezochoa.nyamnyam.screen.game.run;

import com.aramirezochoa.nyamnyam.i18n.LanguageManager;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomConfig;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomConnector;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomInstance;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomLoader;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomLayoutDefinition;
import com.badlogic.gdx.math.MathUtils;

import java.util.ArrayList;
import java.util.List;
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
        floor.setAreaName(areaName);
        return floor;
    }

    public FloorState createGeneratedFloor(long seed) {
        return createGeneratedFloor(seed, AreaDefinition.THE_LOBBY.id());
    }

    public FloorState createDebugFloor(String query, String layoutName) {
        AreaLoader loader = new AreaLoader();
        Map<String, DebugRoom> matches = new TreeMap<>();
        for (String areaName : loader.listNames()) {
            AreaConfig area = loader.load(areaName);
            for (Map.Entry<String, RoomConfig> entry : area.rooms.entrySet()) {
                String path = entry.getKey();
                String qualifiedPath = areaName + "/" + path;
                if (qualifiedPath.equals(query) || qualifiedPath.endsWith("/" + query)) {
                    matches.put(qualifiedPath, new DebugRoom(entry.getValue(), areaName));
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
        RoomConfig config = definition.config();
        if (layoutName != null) {
            List<String> names = new ArrayList<>();
            if (config.layoutDefinitions != null) {
                for (RoomLayoutDefinition layout : config.layoutDefinitions) {
                    if (layout != null && layout.name != null) names.add(layout.name);
                }
            }
            if (!names.contains(layoutName)) {
                throw new IllegalArgumentException(LanguageManager.INSTANCE.getString("debugRoomLayoutNotFound",
                        layoutName, names.isEmpty() ? "-" : String.join(", ", names)));
            }
        }
        RoomInstance room = layoutName == null ? roomLoader.createRandom(config, path, MathUtils.random)
                : roomLoader.create(config, path, layoutName);
        FloorState floor = new FloorState();
        floor.setAreaName(definition.areaName());
        floor.addRoom(path, room, 0, 0);
        PlacedRoom placement = floor.getCurrentPlacement();
        for (RoomConnector door : room.getConnectors()) {
            placement.link(door.getSlot(), new RoomLink(0, door.getSlot()));
        }
        return floor;
    }

    private record DebugRoom(RoomConfig config, String areaName) { }
}
