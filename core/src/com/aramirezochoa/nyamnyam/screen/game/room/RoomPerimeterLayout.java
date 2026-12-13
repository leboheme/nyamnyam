package com.aramirezochoa.nyamnyam.screen.game.room;

import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/** Arranges seeded frame strips and regularly spaced independent lights around existing room exits. */
public final class RoomPerimeterLayout {
    /** Cell coordinates include the implicit perimeter; flips orient a source toward the room interior. */
    public record Placement(String region, int x, int y, int width, int height,
                            boolean flipX, boolean flipY, boolean light) { }
    private record Segment(String region, int length, float weight) { }

    private final List<Segment> horizontal;
    private final List<Segment> vertical;
    private final String corner, horizontalLight, verticalLight;
    private final int lightSpacing, lightOffset;
    private final long seed;

    public RoomPerimeterLayout(FileHandle catalog, long seed) {
        JsonValue root = new JsonReader().parse(catalog);
        if (root.getInt("version") != 1 || root.getInt("tilePixels") != 16) {
            throw new IllegalArgumentException("Unsupported perimeter catalog: " + catalog);
        }
        horizontal = segments(root.require("horizontal"));
        vertical = segments(root.require("vertical"));
        corner = root.require("corner").getString("region");
        JsonValue lights = root.require("lights");
        horizontalLight = lights.require("horizontal").getString("region");
        verticalLight = lights.require("vertical").getString("region");
        lightSpacing = lights.getInt("spacingTiles");
        lightOffset = lights.getInt("offsetTiles");
        if (lightSpacing < 1 || lightOffset < 0 || lightOffset >= lightSpacing) {
            throw new IllegalArgumentException("Invalid perimeter light spacing or offset");
        }
        this.seed = seed;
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
        result.add(new Placement(corner, 0, top, 1, 1, false, false, false));
        result.add(new Placement(corner, right, top, 1, 1, true, false, false));
        result.add(new Placement(corner, 0, 0, 1, 1, false, true, false));
        result.add(new Placement(corner, right, 0, 1, 1, true, true, false));
        Random random = new Random(seed);
        strips(room, result, random, true, top, false);
        strips(room, result, random, true, 0, true);
        strips(room, result, random, false, 0, false);
        strips(room, result, random, false, right, true);
        // The global phase does not depend on strip boundaries or restart after a doorway.
        for (int x = lightOffset; x < room.getWidth(); x += lightSpacing) {
            if (x < 2) continue;
            result.add(new Placement(horizontalLight, x, top, 1, 1, false, false, true));
            result.add(new Placement(horizontalLight, x, 0, 1, 1, false, true, true));
        }
        for (int y = lightOffset; y < room.getHeight(); y += lightSpacing) {
            if (y < 2) continue;
            if (!isDoorCell(room, 0, y)) result.add(new Placement(verticalLight, 0, y, 1, 1, false, false, true));
            if (!isDoorCell(room, right, y)) result.add(new Placement(verticalLight, right, y, 1, 1, true, false, true));
        }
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
                        !alongX && opposite, alongX && opposite, false));
                position += selected.length();
            }
        }
    }

    private boolean isDoorCell(RoomInstance room, int x, int y) {
        float tile = room.getTileSize();
        for (RoomConnector door : room.getConnectors()) {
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
