package com.aramirezochoa.nyamnyam.screen.game.run;

import com.aramirezochoa.nyamnyam.Constant;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomConnector;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomConnector.Side;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/** Bounded seeded growth of one-cell room compositions, with independent area connectivity. */
final class RoomGenerator {
    // Provisional review profile, not a rule about final world size or pacing.
    private static final int MIN_ROOMS = 5;
    private static final int MAX_ROOMS = 7;
    private static final int MAX_ATTEMPTS = 64;

    private final RoomCompositionLoader loader;
    private final WorldConfig world;
    private final List<Template> templates = new ArrayList<Template>();
    private final List<Template> roots = new ArrayList<Template>();
    private boolean hasSplitTemplate;

    RoomGenerator(RoomCompositionLoader loader, WorldConfig world) {
        this.loader = loader;
        this.world = world;
        for (String name : world.compositions) {
            PlacedRoom preview = loader.load(name, 0, 0, world.theme);
            EnumSet<Side> sides = EnumSet.noneOf(Side.class);
            for (int a = 0; a < preview.getAreas().size; a++) {
                PlacedArea area = preview.getAreas().get(a);
                for (RoomConnector door : area.getRoom().getConnectors()) {
                    sides.add(door.getSide());
                    try {
                        RoomEntryResolver.atConnector(area.getRoom(), door,
                                Constant.AVATAR_DIMENSION.x, Constant.AVATAR_DIMENSION.y);
                    } catch (IllegalStateException exception) {
                        throw new IllegalArgumentException("Invalid arrival in composition '" + name
                                + "' area[" + a + "] door '" + door.getSlot() + "'", exception);
                    }
                }
            }
            if (sides.isEmpty()) throw new IllegalArgumentException("Composition has no exterior access: " + name);
            Template template = new Template(name, preview);
            templates.add(template);
            if (sides.size() >= 3) roots.add(template);
            hasSplitTemplate |= preview.getAreas().size == 2;
        }
        if (roots.isEmpty()) {
            throw new IllegalArgumentException("The current generation profile needs a composition with at least three door sides");
        }
    }

    FloorState generate(long seed) {
        Random random = new Random(seed);
        int roomCount = MIN_ROOMS + random.nextInt(MAX_ROOMS - MIN_ROOMS + 1);
        String reason = "No compatible placement";
        for (int attempt = 0; attempt < MAX_ATTEMPTS; attempt++) {
            FloorState floor = new FloorState(seed);
            Template root = roots.get(random.nextInt(roots.size()));
            floor.addPlacement(loader.load(root.name, 0, 0, world.theme));
            while (floor.getRooms().size < roomCount) {
                List<Candidate> choices = candidates(floor);
                if (choices.isEmpty()) break;
                Candidate choice = choices.get(random.nextInt(choices.size()));
                int added = floor.addPlacement(loader.load(choice.template.name, choice.x, choice.y, world.theme));
                connectNeighbors(floor, added);
            }
            if (floor.getRooms().size != roomCount) {
                reason = "No free compatible position for all rooms";
                continue;
            }
            if (!hasReviewShape(floor)) {
                reason = "No branch, dead end, two-axis route or required format mix";
                continue;
            }
            try {
                FloorConnectivityValidator.validate(floor, 0, 0);
                return floor;
            } catch (IllegalStateException exception) {
                reason = exception.getMessage();
            }
        }
        throw new IllegalStateException("Could not generate " + roomCount + " connected rooms for seed " + seed
                + " after " + MAX_ATTEMPTS + " attempts: " + reason);
    }

    private List<Candidate> candidates(FloorState floor) {
        List<Candidate> result = new ArrayList<Candidate>();
        for (PlacedRoom room : floor.getRooms()) {
            for (Side side : Side.values()) {
                if (!hasFreeDoor(room, side)) continue;
                int x = room.getModuleX() + side.x, y = room.getModuleY() + side.y;
                if (roomAt(floor, x, y) >= 0) continue;
                for (Template template : templates) {
                    if (hasFreeDoor(template.preview, side.opposite())) {
                        result.add(new Candidate(template, x, y));
                    }
                }
            }
        }
        return result;
    }

    private boolean hasFreeDoor(PlacedRoom room, Side side) {
        for (PlacedArea area : room.getAreas()) {
            for (RoomConnector door : area.getRoom().getConnectors()) {
                if (door.getSide() == side && area.getLink(door.getSlot()) == null) return true;
            }
        }
        return false;
    }

    private int roomAt(FloorState floor, int x, int y) {
        for (int i = 0; i < floor.getRooms().size; i++) {
            PlacedRoom room = floor.getRooms().get(i);
            if (room.getModuleX() == x && room.getModuleY() == y) return i;
        }
        return -1;
    }

    /** Complete available facing connections to every occupied neighbor, allowing loops. */
    private void connectNeighbors(FloorState floor, int added) {
        PlacedRoom room = floor.getRooms().get(added);
        for (Side side : Side.values()) {
            int neighbor = roomAt(floor, room.getModuleX() + side.x, room.getModuleY() + side.y);
            if (neighbor < 0) continue;
            List<Door> first = freeDoors(room, side);
            List<Door> second = freeDoors(floor.getRooms().get(neighbor), side.opposite());
            // First match equivalent lower/upper slots, then pair any remaining mouths.
            // Slot bands are authoring roles, not a requirement for equal physical coordinates.
            for (int pass = 0; pass < 2; pass++) {
                for (Door door : first) {
                    if (door.used) continue;
                    for (int i = 0; i < second.size(); i++) {
                        Door target = second.get(i);
                        if (pass == 0 && door.band != target.band) continue;
                        floor.connectAreas(added, door.area, door.connector.getSlot(),
                                neighbor, target.area, target.connector.getSlot());
                        door.used = true;
                        second.remove(i);
                        break;
                    }
                }
            }
        }
    }

    private List<Door> freeDoors(PlacedRoom room, Side side) {
        List<Door> result = new ArrayList<Door>();
        for (int a = 0; a < room.getAreas().size; a++) {
            PlacedArea area = room.getAreas().get(a);
            for (RoomConnector door : area.getRoom().getConnectors()) {
                if (door.getSide() == side && area.getLink(door.getSlot()) == null) {
                    int band = room.getAreas().size == 2 ? a : door.getSlot().charAt(1) - '0';
                    result.add(new Door(a, door, band));
                }
            }
        }
        result.sort(Comparator.comparingInt(door -> door.band));
        return result;
    }

    private boolean hasReviewShape(FloorState floor) {
        boolean branch = false, deadEnd = false, horizontal = false, vertical = false, split = false;
        for (PlacedRoom room : floor.getRooms()) {
            Set<Integer> neighbors = new HashSet<Integer>();
            split |= room.getAreas().size == 2;
            for (PlacedArea area : room.getAreas()) {
                for (RoomLink link : area.getLinks().values()) {
                    neighbors.add(link.getRoomIndex());
                    PlacedRoom target = floor.getRooms().get(link.getRoomIndex());
                    horizontal |= room.getModuleX() != target.getModuleX();
                    vertical |= room.getModuleY() != target.getModuleY();
                }
            }
            branch |= neighbors.size() >= 3;
            deadEnd |= neighbors.size() == 1;
        }
        return branch && deadEnd && horizontal && vertical && (!hasSplitTemplate || split);
    }

    private static final class Template {
        final String name;
        final PlacedRoom preview;
        Template(String name, PlacedRoom preview) { this.name = name; this.preview = preview; }
    }

    private static final class Candidate {
        final Template template;
        final int x, y;
        Candidate(Template template, int x, int y) { this.template = template; this.x = x; this.y = y; }
    }

    private static final class Door {
        final int area, band;
        final RoomConnector connector;
        boolean used;
        Door(int area, RoomConnector connector, int band) {
            this.area = area;
            this.connector = connector;
            this.band = band;
        }
    }
}
