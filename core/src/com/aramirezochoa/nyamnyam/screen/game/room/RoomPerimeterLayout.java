package com.aramirezochoa.nyamnyam.screen.game.room;

import static com.aramirezochoa.nyamnyam.Constant.WORLD_TILE_PIXELS;

import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.Set;

/** Arranges seeded frame strips around existing room exits. */
public final class RoomPerimeterLayout {
    /** Cell coordinates include the implicit perimeter; flips orient a source toward the room interior. */
    public record Placement(String region, int x, int y, int width, int height,
                            boolean flipX, boolean flipY) { }
    private record Segment(String region, int length, float weight) { }

    private final List<Segment> horizontal;
    private final List<Segment> vertical;
    private final String corner;
    private final long seed;
    private final Set<String> linkedSlots;

    public RoomPerimeterLayout(FileHandle catalog, long seed, Set<String> linkedSlots) {
        JsonValue root = new JsonReader().parse(catalog);
        if (root.getInt("version") != 1 || root.getInt("tilePixels") != WORLD_TILE_PIXELS) {
            throw new IllegalArgumentException("Unsupported perimeter catalog: " + catalog);
        }
        horizontal = segments(root.require("horizontal"));
        vertical = segments(root.require("vertical"));
        corner = root.require("corner").getString("region");
        this.seed = seed;
        this.linkedSlots = Set.copyOf(linkedSlots);
    }

    private List<Segment> segments(JsonValue entries) {
        List<Segment> result = new ArrayList<>();
        boolean fallback = false;
        for (JsonValue item : entries) {
            Segment segment = new Segment(item.getString("region"), item.getInt("length"), item.getFloat("weight"));
            if (segment.length() < 1 || !Float.isFinite(segment.weight()) || segment.weight() <= 0) {
                throw new IllegalArgumentException("Invalid perimeter segment: " + segment.region());
            }
            result.add(segment);
            fallback |= segment.length() == 1;
        }
        if (!fallback) throw new IllegalArgumentException("Perimeter strips require a one-cell fallback");
        return result;
    }

    public List<Placement> compose(RoomInstance room) {
        List<Placement> result = new ArrayList<>();
        int right = room.getWidth() + 1, top = room.getHeight() + 1;
        result.add(new Placement(corner, 0, top, 1, 1, false, false));
        result.add(new Placement(corner, right, top, 1, 1, true, false));
        result.add(new Placement(corner, 0, 0, 1, 1, false, true));
        result.add(new Placement(corner, right, 0, 1, 1, true, true));
        Random random = new Random(seed);
        strips(room, result, random, true, top, false);
        strips(room, result, random, true, 0, true);
        strips(room, result, random, false, 0, false);
        strips(room, result, random, false, right, true);
        return Collections.unmodifiableList(result);
    }

    private void strips(RoomInstance room, List<Placement> result, Random random,
                        boolean alongX, int fixed, boolean opposite) {
        List<Segment> candidates = alongX ? horizontal : vertical;
        int limit = alongX ? room.getWidth() : room.getHeight();
        int position = 1;
        while (position <= limit) {
            if (isDoorCell(room, alongX ? position : fixed, alongX ? fixed : position)) {
                position++;
                continue;
            }
            int end = position;
            while (end <= limit && !isDoorCell(room, alongX ? end : fixed, alongX ? fixed : end)) end++;
            while (position < end) {
                Segment selected = null;
                double total = 0;
                for (Segment candidate : candidates) {
                    if (candidate.length() > end - position) continue;
                    total += candidate.weight();
                    if (selected == null || random.nextDouble() * total < candidate.weight()) selected = candidate;
                }
                if (selected == null) throw new IllegalStateException("No perimeter segment fits the remaining span");
                result.add(new Placement(selected.region(), alongX ? position : fixed, alongX ? fixed : position,
                        alongX ? selected.length() : 1, alongX ? 1 : selected.length(),
                        !alongX && opposite, alongX && opposite));
                position += selected.length();
            }
        }
    }

    private boolean isDoorCell(RoomInstance room, int x, int y) {
        float tile = room.getTileSize();
        for (RoomConnector door : room.getConnectors()) {
            if (!linkedSlots.contains(door.getSlot())) continue;
            char side = door.getSlot().charAt(0);
            if ((side == 'W' && x == 0 && door.getX() == 0
                    || side == 'E' && x == room.getWidth() + 1 && door.getX() == room.getWidth() * tile)
                    && y * tile >= door.getY() + tile && y * tile < door.getY() + tile + door.getHeight()) {
                return true;
            }
        }
        return false;
    }
}
