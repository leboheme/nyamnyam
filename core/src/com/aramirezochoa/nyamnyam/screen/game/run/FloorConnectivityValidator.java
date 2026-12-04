package com.aramirezochoa.nyamnyam.screen.game.run;

import com.aramirezochoa.nyamnyam.screen.game.room.RoomConnector;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** Validates reciprocal door links and reachability before a floor enters gameplay. */
public final class FloorConnectivityValidator {
    private FloorConnectivityValidator() { }

    public static void validate(FloorState floor) {
        if (floor.getRooms().isEmpty()) throw new IllegalStateException("Floor has no rooms");
        for (PlacedRoom room : floor.getRooms()) {
            for (Map.Entry<String, RoomLink> entry : room.getLinks().entrySet()) {
                RoomConnector source = connector(room, entry.getKey());
                RoomLink link = entry.getValue();
                PlacedRoom target = floor.getRooms().get(link.getRoomIndex());
                RoomConnector destination = connector(target, link.getSlot());
                RoomLink reverse = target.getLink(link.getSlot());
                if (room == target || source.getSide().opposite() != destination.getSide()
                        || !target.occupies(room.getModuleX() + source.getModuleX() + source.getSide().x,
                                room.getModuleY() + source.getModuleY() + source.getSide().y)
                        || reverse == null || floor.getRooms().get(reverse.getRoomIndex()) != room
                        || !entry.getKey().equals(reverse.getSlot())) {
                    throw new IllegalStateException("Invalid door link: " + room.getTemplatePath() + " " + entry.getKey());
                }
            }
        }

        Set<Integer> reached = new HashSet<Integer>();
        ArrayDeque<Integer> pending = new ArrayDeque<Integer>();
        reached.add(0);
        pending.add(0);
        while (!pending.isEmpty()) {
            for (RoomLink link : floor.getRooms().get(pending.remove()).getLinks().values()) {
                if (reached.add(link.getRoomIndex())) pending.add(link.getRoomIndex());
            }
        }
        if (reached.size() != floor.getRooms().size) {
            throw new IllegalStateException("Floor contains unreachable rooms");
        }
    }

    private static RoomConnector connector(PlacedRoom room, String slot) {
        for (RoomConnector door : room.getRoom().getConnectors()) {
            if (door.getSlot().equals(slot)) return door;
        }
        throw new IllegalStateException("Unknown door: " + room.getTemplatePath() + " " + slot);
    }
}
