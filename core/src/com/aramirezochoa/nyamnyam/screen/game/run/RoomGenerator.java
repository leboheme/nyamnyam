package com.aramirezochoa.nyamnyam.screen.game.run;

import com.aramirezochoa.nyamnyam.Constant;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomConnector;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomInstance;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomLoader;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomMaterial;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomModule;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.NYAM_LOGICAL_WIDTH;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.NYAM_LOGICAL_HEIGHT;

/** Grows a seeded floor by fitting authored rooms to available doors on the map grid. */
final class RoomGenerator {
    private static final String INTRO_PATH = "1x1/intro";
    private static final int MIN_ROOMS = 5;
    private static final int MAX_ROOMS = 7;
    private static final int MAX_ATTEMPTS = 64;

    private final RoomLoader loader;
    private final AreaConfig area;
    private final List<PlacedRoom> catalog = new ArrayList<PlacedRoom>();
    private final List<PlacedRoom> roots = new ArrayList<PlacedRoom>();
    private final boolean hasIntro;

    RoomGenerator(RoomLoader loader, AreaConfig area) {
        this.loader = loader;
        this.area = area;
        hasIntro = area.rooms.containsKey(INTRO_PATH);
        List<String> paths = new ArrayList<String>(area.rooms.keySet());
        Collections.sort(paths);
        for (String path : paths) {
            RoomInstance preview = loader.create(area.rooms.get(path), path, null);
            int baseHeight = Constant.AREA_ROOM_TILES_HEIGHT;
            if (preview.getWidth() != Constant.AREA_ROOM_TILES_WIDTH
                    || (preview.getHeight() != baseHeight && preview.getHeight() != 2 * baseHeight)
                    || preview.getTileSize() != Constant.TILE_SIZE) {
                throw new IllegalArgumentException("Unexpected area room dimensions: " + path);
            }
            for (RoomConnector door : preview.getConnectors()) {
                if (area.previewRoom != null) continue;
                try {
                    RoomEntryResolver.atConnector(preview, door, NYAM_LOGICAL_WIDTH, NYAM_LOGICAL_HEIGHT);
                } catch (IllegalStateException exception) {
                    throw new IllegalArgumentException("Invalid arrival at " + path + " " + door.getSlot(), exception);
                }
            }
            PlacedRoom template = new PlacedRoom(path, preview, 0, 0);
            if (INTRO_PATH.equals(path)) {
                if (preview.getHeight() != baseHeight) throw new IllegalArgumentException("Intro must be a 1x1 room");
                continue;
            }
            catalog.add(template);
            if (!hasIntro && preview.getHeight() == baseHeight) roots.add(template);
        }
        if (area.previewRoom == null && !hasIntro && roots.isEmpty()) throw new IllegalArgumentException("Area needs a 1x1 starting room");
    }

    FloorState generate(long seed) {
        Random random = new Random(seed);
        if (area.previewRoom != null) {
            FloorState floor = new FloorState(seed);
            floor.addPlacement(createRoom(area.previewRoom, 0, 0, random));
            return floor;
        }
        int roomCount = MIN_ROOMS + random.nextInt(MAX_ROOMS - MIN_ROOMS + 1);
        for (int attempt = 0; attempt < MAX_ATTEMPTS; attempt++) {
            FloorState floor = new FloorState(seed);
            String rootPath = hasIntro ? INTRO_PATH : roots.get(random.nextInt(roots.size())).getTemplatePath();
            floor.addPlacement(createRoom(rootPath, 0, 0, random));
            while (floor.getRooms().size < roomCount) {
                List<Placement> choices = candidates(floor);
                if (choices.isEmpty()) break;
                Placement choice = choices.get(random.nextInt(choices.size()));
                int added = floor.addPlacement(createRoom(choice.path, choice.x, choice.y, random));
                connectNeighbors(floor, added);
            }
            if (floor.getRooms().size == roomCount && hasReviewShape(floor)) {
                FloorConnectivityValidator.validate(floor);
                return floor;
            }
        }
        throw new IllegalStateException("Could not generate " + roomCount + " connected rooms for seed " + seed);
    }

    private List<Placement> candidates(FloorState floor) {
        List<Placement> result = new ArrayList<Placement>();
        Set<String> seen = new HashSet<String>();
        for (PlacedRoom room : floor.getRooms()) {
            for (RoomConnector door : room.getRoom().getConnectors()) {
                if (room.getLink(door.getSlot()) != null) continue;
                int nextX = room.getModuleX() + door.getModuleX() + door.getSide().x;
                int nextY = room.getModuleY() + door.getModuleY() + door.getSide().y;
                if (roomAt(floor, nextX, nextY) >= 0) continue;
                for (PlacedRoom template : catalog) {
                    for (RoomConnector entrance : template.getRoom().getConnectors()) {
                        if (entrance.getSide() != door.getSide().opposite()) continue;
                        int x = nextX - entrance.getModuleX(), y = nextY - entrance.getModuleY();
                        boolean available = true;
                        for (RoomModule module : template.getRoom().getFootprint()) {
                            if (roomAt(floor, x + module.getX(), y + module.getY()) >= 0) available = false;
                        }
                        String path = template.getTemplatePath();
                        if (available && seen.add(path + ":" + x + ":" + y)
                                && canConnectNeighbors(floor, template, x, y)) {
                            result.add(new Placement(path, x, y));
                        }
                    }
                }
            }
        }
        return result;
    }

    private boolean canConnectNeighbors(FloorState floor, PlacedRoom template, int x, int y) {
        Set<Integer> neighbors = new HashSet<Integer>();
        for (RoomModule module : template.getRoom().getFootprint()) {
            for (RoomConnector.Side side : RoomConnector.Side.values()) {
                int neighbor = roomAt(floor, x + module.getX() + side.x, y + module.getY() + side.y);
                if (neighbor >= 0) neighbors.add(neighbor);
            }
        }
        for (Integer neighbor : neighbors) {
            PlacedRoom target = floor.getRooms().get(neighbor);
            boolean compatible = false;
            for (int d = 0; d < template.getRoom().getConnectors().size; d++) {
                RoomConnector door = template.getRoom().getConnectors().get(d);
                int nextX = x + door.getModuleX() + door.getSide().x;
                int nextY = y + door.getModuleY() + door.getSide().y;
                for (int e = 0; e < target.getRoom().getConnectors().size; e++) {
                    RoomConnector entrance = target.getRoom().getConnectors().get(e);
                    if (entrance.getSide() == door.getSide().opposite()
                            && target.getLink(entrance.getSlot()) == null
                            && target.getModuleX() + entrance.getModuleX() == nextX
                            && target.getModuleY() + entrance.getModuleY() == nextY) {
                        compatible = true;
                        break;
                    }
                }
                if (compatible) break;
            }
            if (!compatible) return false;
        }
        return true;
    }

    private PlacedRoom createRoom(String path, int x, int y, Random random) {
        RoomInstance room = loader.createRandom(area.rooms.get(path), path, random);
        room.setAppearance(RoomMaterial.SOLID, area.theme);
        return new PlacedRoom(path, room, x, y);
    }

    private int roomAt(FloorState floor, int x, int y) {
        for (int i = 0; i < floor.getRooms().size; i++) {
            if (floor.getRooms().get(i).occupies(x, y)) return i;
        }
        return -1;
    }

    private void connectNeighbors(FloorState floor, int added) {
        PlacedRoom room = floor.getRooms().get(added);
        for (RoomConnector door : room.getRoom().getConnectors()) {
            int x = room.getModuleX() + door.getModuleX(), y = room.getModuleY() + door.getModuleY();
            int neighbor = roomAt(floor, x + door.getSide().x, y + door.getSide().y);
            if (neighbor < 0) continue;
            PlacedRoom target = floor.getRooms().get(neighbor);
            for (RoomConnector entrance : target.getRoom().getConnectors()) {
                if (entrance.getSide() != door.getSide().opposite() || target.getLink(entrance.getSlot()) != null
                        || target.getModuleX() + entrance.getModuleX() != x + door.getSide().x
                        || target.getModuleY() + entrance.getModuleY() != y + door.getSide().y) continue;
                floor.connect(added, door.getSlot(), neighbor, entrance.getSlot());
                break;
            }
        }
    }

    private boolean hasReviewShape(FloorState floor) {
        boolean branch = false, deadEnd = false, horizontal = false, vertical = false, tall = false;
        for (PlacedRoom room : floor.getRooms()) {
            Set<Integer> neighbors = new HashSet<Integer>();
            tall |= room.getRoom().getFootprint().size > 1;
            for (RoomConnector door : room.getRoom().getConnectors()) {
                RoomLink link = room.getLink(door.getSlot());
                if (link == null) continue;
                neighbors.add(link.getRoomIndex());
                horizontal |= door.getSide().x != 0;
                vertical |= door.getSide().y != 0;
            }
            branch |= neighbors.size() >= 3;
            deadEnd |= neighbors.size() == 1;
        }
        return branch && deadEnd && horizontal && vertical && tall;
    }

    private static final class Placement {
        private final String path;
        private final int x, y;

        Placement(String path, int x, int y) {
            this.path = path;
            this.x = x;
            this.y = y;
        }
    }
}
