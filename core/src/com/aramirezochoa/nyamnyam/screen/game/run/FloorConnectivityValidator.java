package com.aramirezochoa.nyamnyam.screen.game.run;

import com.aramirezochoa.nyamnyam.screen.game.room.RoomConnector;

import java.util.Map;

/** Validates authored connections and area reachability once, before creating live systems. */
public final class FloorConnectivityValidator {
    private FloorConnectivityValidator() { }

    public static void validate(FloorState floor, int entryRoom, int entryArea) {
        if (floor == null || entryRoom < 0 || entryRoom >= floor.getRooms().size
                || entryArea < 0 || entryArea >= floor.getRooms().get(entryRoom).getAreas().size) {
            throw new IllegalArgumentException("Connectivity validation requires an existing entry area");
        }

        int roomCount = floor.getRooms().size;
        int[] offsets = new int[roomCount + 1];
        for (int r = 0; r < roomCount; r++) {
            PlacedRoom room = floor.getRooms().get(r);
            if (room.getAreas().size < 1 || room.getAreas().size > 2) {
                throw new IllegalStateException("Room[" + r + "] must contain one or two areas");
            }
            offsets[r + 1] = offsets[r] + room.getAreas().size;
            if (room.getAreas().size == 2
                    && room.getAreas().get(0).getRoom().getPortals().size == 1
                    && room.getAreas().get(1).getRoom().getPortals().size == 1
                    && !room.hasInternalPortalConnection()) {
                throw new IllegalStateException("Incompatible internal portal mouths in room[" + r
                        + "] '" + room.getTemplatePath() + "'");
            }
            for (int a = 0; a < room.getAreas().size; a++) {
                validateDoors(floor, r, a);
            }
        }

        // Temporary traversal data only: no second graph is retained alongside the floor.
        int areaCount = offsets[roomCount];
        int[] nodeRooms = new int[areaCount];
        int[] nodeAreas = new int[areaCount];
        for (int r = 0; r < roomCount; r++) {
            for (int a = 0; a < floor.getRooms().get(r).getAreas().size; a++) {
                nodeRooms[offsets[r] + a] = r;
                nodeAreas[offsets[r] + a] = a;
            }
        }
        boolean[] reached = new boolean[areaCount];
        int[] queue = new int[areaCount];
        int head = 0, tail = 0;
        int start = offsets[entryRoom] + entryArea;
        queue[tail++] = start;
        reached[start] = true;
        while (head < tail) {
            int node = queue[head++];
            int r = nodeRooms[node], a = nodeAreas[node];
            PlacedRoom room = floor.getRooms().get(r);
            for (RoomLink link : room.getAreas().get(a).getLinks().values()) {
                int destination = offsets[link.getRoomIndex()] + link.getAreaIndex();
                if (!reached[destination]) {
                    reached[destination] = true;
                    queue[tail++] = destination;
                }
            }
            if (room.hasInternalPortalConnection()) {
                int other = offsets[r] + (a == 0 ? 1 : 0);
                if (!reached[other]) {
                    reached[other] = true;
                    queue[tail++] = other;
                }
            }
        }

        StringBuilder unreachable = new StringBuilder();
        for (int node = 0; node < areaCount; node++) {
            if (reached[node]) continue;
            if (unreachable.length() > 0) unreachable.append(", ");
            unreachable.append(describe(floor, nodeRooms[node], nodeAreas[node]));
        }
        if (unreachable.length() > 0) {
            throw new IllegalStateException("Unreachable areas from " + describe(floor, entryRoom, entryArea)
                    + ": " + unreachable);
        }
    }

    private static void validateDoors(FloorState floor, int roomIndex, int areaIndex) {
        PlacedArea area = floor.getRooms().get(roomIndex).getAreas().get(areaIndex);
        for (Map.Entry<String, RoomLink> entry : area.getLinks().entrySet()) {
            String slot = entry.getKey();
            RoomLink link = entry.getValue();
            String source = describe(floor, roomIndex, areaIndex) + " door '" + slot + "'";
            RoomConnector entrance = connector(area, slot);
            if (entrance == null) throw new IllegalStateException("Linked door does not exist: " + source);
            if (link == null || link.getRoomIndex() < 0 || link.getRoomIndex() >= floor.getRooms().size) {
                throw new IllegalStateException("Invalid destination room for " + source);
            }
            PlacedRoom destination = floor.getRooms().get(link.getRoomIndex());
            if (link.getRoomIndex() == roomIndex || link.getAreaIndex() < 0
                    || link.getAreaIndex() >= destination.getAreas().size) {
                throw new IllegalStateException("Invalid destination area for " + source);
            }
            PlacedArea target = destination.getAreas().get(link.getAreaIndex());
            RoomConnector exit = connector(target, link.getSlot());
            if (exit == null) throw new IllegalStateException("Destination door does not exist for " + source);
            if (!opposite(entrance.getSlot().charAt(0), exit.getSlot().charAt(0))) {
                throw new IllegalStateException("Linked doors must face opposite sides: " + source);
            }
            RoomLink reverse = target.getLink(link.getSlot());
            if (reverse == null || reverse.getRoomIndex() != roomIndex || reverse.getAreaIndex() != areaIndex
                    || !slot.equals(reverse.getSlot())) {
                throw new IllegalStateException("Missing reciprocal door link for " + source);
            }
        }
    }

    private static RoomConnector connector(PlacedArea area, String slot) {
        for (RoomConnector connector : area.getRoom().getConnectors()) {
            if (connector.getSlot().equals(slot)) return connector;
        }
        return null;
    }

    private static boolean opposite(char first, char second) {
        return first == 'W' && second == 'E' || first == 'E' && second == 'W'
                || first == 'N' && second == 'S' || first == 'S' && second == 'N';
    }

    private static String describe(FloorState floor, int roomIndex, int areaIndex) {
        return "room[" + roomIndex + "] '" + floor.getRooms().get(roomIndex).getTemplatePath()
                + "' area[" + areaIndex + "]";
    }
}
