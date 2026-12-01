package com.aramirezochoa.nyamnyam.screen.game.run;

import com.aramirezochoa.nyamnyam.Constant;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomConnector;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomInstance;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomLoader;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomMaterial;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomConnector.Side;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/** Bounded seeded growth from independent areas and layouts, with area-level connectivity. */
final class RoomGenerator {
    // Provisional review profile, not a rule about final world size or pacing.
    private static final int MIN_ROOMS = 5;
    private static final int MAX_ROOMS = 7;
    private static final int MAX_ATTEMPTS = 64;

    private static final int MAX_PAIR_ATTEMPTS = 32;
    private enum Format { FULL, SPLIT }

    private final RoomLoader loader;
    private final WorldConfig world;
    private final List<AreaTemplate> small = new ArrayList<AreaTemplate>();
    private final List<AreaTemplate> large = new ArrayList<AreaTemplate>();
    private final List<AreaTemplate> roots = new ArrayList<AreaTemplate>();

    RoomGenerator(RoomLoader loader, WorldConfig world) {
        this.loader = loader;
        this.world = world;
        List<String> paths = new ArrayList<String>(world.areas.keySet());
        Collections.sort(paths);
        for (String path : paths) {
            RoomInstance preview = loader.create(world.areas.get(path), path, null);
            int height = preview.getHeight() == 11 ? 11 : 23;
            validateArea(preview, height, path);
            AreaTemplate template = new AreaTemplate(path, preview);
            (height == 11 ? small : large).add(template);
            EnumSet<Side> sides = EnumSet.noneOf(Side.class);
            for (RoomConnector door : preview.getConnectors()) {
                sides.add(door.getSide());
                try {
                    RoomEntryResolver.atConnector(preview, door,
                            Constant.AVATAR_DIMENSION.x, Constant.AVATAR_DIMENSION.y);
                } catch (IllegalStateException exception) {
                    throw new IllegalArgumentException("Invalid arrival in area '" + path
                            + "' door '" + door.getSlot() + "'", exception);
                }
            }
            if (height == 23 && sides.size() >= 3) roots.add(template);
        }
        if (roots.isEmpty()) {
            throw new IllegalArgumentException("The current generation profile needs a large area with at least three door sides");
        }
    }

    FloorState generate(long seed) {
        Random random = new Random(seed);
        int roomCount = MIN_ROOMS + random.nextInt(MAX_ROOMS - MIN_ROOMS + 1);
        String reason = "No compatible placement";
        for (int attempt = 0; attempt < MAX_ATTEMPTS; attempt++) {
            FloorState floor = new FloorState(seed);
            AreaTemplate root = roots.get(random.nextInt(roots.size()));
            floor.addPlacement(createRoom(root, null, 0, 0, random));
            while (floor.getRooms().size < roomCount) {
                List<Candidate> choices = candidates(floor);
                if (choices.isEmpty()) break;
                Candidate choice = chooseCandidate(choices, random);
                PlacedRoom room = randomRoom(choice, random);
                if (room == null) break;
                int added = floor.addPlacement(room);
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
                if (poolHasDoor(large, side.opposite())) result.add(new Candidate(Format.FULL, side.opposite(), x, y));
                if (poolHasDoor(small, side.opposite())) result.add(new Candidate(Format.SPLIT, side.opposite(), x, y));
            }
        }
        return result;
    }

    private Candidate chooseCandidate(List<Candidate> candidates, Random random) {
        List<Candidate> full = new ArrayList<Candidate>();
        List<Candidate> split = new ArrayList<Candidate>();
        for (Candidate candidate : candidates) {
            (candidate.format == Format.FULL ? full : split).add(candidate);
        }
        List<Candidate> available = full.isEmpty() ? split : split.isEmpty() ? full
                : random.nextBoolean() ? full : split;
        return available.get(random.nextInt(available.size()));
    }

    private boolean poolHasDoor(List<AreaTemplate> pool, Side side) {
        for (AreaTemplate area : pool) if (hasDoor(area, side)) return true;
        return false;
    }

    private boolean hasDoor(AreaTemplate area, Side side) {
        for (RoomConnector door : area.preview.getConnectors()) if (door.getSide() == side) return true;
        return false;
    }

    private PlacedRoom randomRoom(Candidate candidate, Random random) {
        if (candidate.format == Format.FULL) {
            List<AreaTemplate> matching = new ArrayList<AreaTemplate>();
            for (AreaTemplate area : large) if (hasDoor(area, candidate.side)) matching.add(area);
            return createRoom(matching.get(random.nextInt(matching.size())), null, candidate.x, candidate.y, random);
        }
        for (int attempt = 0; attempt < MAX_PAIR_ATTEMPTS; attempt++) {
            // Neither half is assigned a partner, role, orientation or population in the catalog.
            AreaTemplate lower = small.get(random.nextInt(small.size()));
            AreaTemplate upper = small.get(random.nextInt(small.size()));
            if (!hasDoor(lower, candidate.side) && !hasDoor(upper, candidate.side)) continue;
            if (!compatiblePortals(lower, upper)) continue;
            return createRoom(lower, upper, candidate.x, candidate.y, random);
        }
        return null;
    }

    private boolean compatiblePortals(AreaTemplate first, AreaTemplate second) {
        return first.preview.getPortals().size == 0 || second.preview.getPortals().size == 0
                || first.preview.getPortals().first().getLength() == second.preview.getPortals().first().getLength();
    }

    private PlacedRoom createRoom(AreaTemplate first, AreaTemplate second, int x, int y, Random random) {
        RoomInstance lower = loader.createRandom(world.areas.get(first.path), first.path, random);
        lower.setAppearance(RoomMaterial.SOLID, world.theme);
        PlacedRoom room = new PlacedRoom(null, first.path, lower, x, y);
        if (second != null) {
            RoomInstance upper = loader.createRandom(world.areas.get(second.path), second.path, random);
            upper.setAppearance(RoomMaterial.SOLID, world.theme);
            room.addUpperArea(second.path, upper);
        }
        return room;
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
        return branch && deadEnd && horizontal && vertical && (small.isEmpty() || split);
    }

    private static final class AreaTemplate {
        final String path;
        final RoomInstance preview;
        AreaTemplate(String path, RoomInstance preview) { this.path = path; this.preview = preview; }
    }

    private static final class Candidate {
        final Format format;
        final Side side;
        final int x, y;
        Candidate(Format format, Side side, int x, int y) {
            this.format = format;
            this.side = side;
            this.x = x;
            this.y = y;
        }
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
    private static void validateArea(RoomInstance room, int expectedHeight, String path) {
        if (room.getWidth() != 18 || room.getHeight() != expectedHeight || room.getTileSize() != Constant.TILE_SIZE) {
            throw new IllegalArgumentException("Area requires 18x" + expectedHeight
                    + " cells with " + Constant.TILE_SIZE + "px tiles: " + path);
        }
        int mouths = room.getPortals().size;
        if (expectedHeight == 23 ? mouths != 0 && mouths != 2 : mouths > 1) {
            throw new IllegalArgumentException("Invalid portal count for area: " + path);
        }
    }

}
