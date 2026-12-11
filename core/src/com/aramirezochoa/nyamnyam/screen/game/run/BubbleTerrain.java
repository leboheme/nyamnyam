package com.aramirezochoa.nyamnyam.screen.game.run;

import com.aramirezochoa.nyamnyam.screen.game.room.CollisionWorld;
import com.aramirezochoa.nyamnyam.screen.game.room.TileType;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.FloatArray;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.*;

/** Terrain clearance for bubble movement, shots and contact propagation. */
public class BubbleTerrain {
    private final CollisionWorld world;
    private final FloatArray placementXs = new FloatArray(16);
    private final FloatArray placementYs = new FloatArray(16);

    public BubbleTerrain(CollisionWorld world) {
        this.world = world;
    }

    public boolean canOccupy(float x, float y, float width, float height) {
        int tileSize = world.getTileSize();
        if (world.isEnclosed() && (x < tileSize - BUBBLE_TERRAIN_EDGE_EPSILON || y < tileSize - BUBBLE_TERRAIN_EDGE_EPSILON
                || x + width > world.getWidth() - tileSize + BUBBLE_TERRAIN_EDGE_EPSILON
                || y + height > world.getHeight() - tileSize + BUBBLE_TERRAIN_EDGE_EPSILON)) return false;
        if (!world.containsBounds(x, y, width, height)) return false;
        int left = (int) Math.floor((x + BUBBLE_TERRAIN_EDGE_EPSILON) / tileSize);
        int right = (int) Math.floor((x + width - BUBBLE_TERRAIN_EDGE_EPSILON) / tileSize);
        int bottom = (int) Math.floor((y + BUBBLE_TERRAIN_EDGE_EPSILON) / tileSize);
        int top = (int) Math.floor((y + height - BUBBLE_TERRAIN_EDGE_EPSILON) / tileSize);
        for (int tx = left; tx <= right; tx++) {
            for (int ty = bottom; ty <= top; ty++) {
                if (!world.hasTile(tx, ty)) continue;
                TileType type = world.getTileType(tx, ty);
                if (type == TileType.SLAB) {
                    if (y + height > (ty + 1) * tileSize + BUBBLE_TERRAIN_EDGE_EPSILON) return false;
                } else if (type != TileType.UPPER_HALF || y + height >
                        (ty + type.solidBottomFraction()) * tileSize + BUBBLE_TERRAIN_EDGE_EPSILON) return false;
            }
        }
        return true;
    }

    /** Nearest clear origin within a bounded local search. Candidate coordinates come from tile
     * faces and room limits, not a scan of every pixel. Does not move the body after creation.
     */
    public boolean findFreePosition(float x, float y, float width, float height,
                                    float maxOffsetX, float maxOffsetY, Vector2 result) {
        if (canOccupy(x, y, width, height)) {
            result.set(x, y);
            return true;
        }
        placementXs.clear();
        placementYs.clear();
        placementXs.add(x);
        placementYs.add(y);
        int tile = world.getTileSize();
        addPlacement(placementXs, tile, x, maxOffsetX);
        addPlacement(placementXs, world.getWidth() - tile - width, x, maxOffsetX);
        addPlacement(placementYs, tile, y, maxOffsetY);
        addPlacement(placementYs, world.getHeight() - tile - height, y, maxOffsetY);
        int left = (int) Math.floor((x - maxOffsetX) / tile);
        int right = (int) Math.floor((x + width + maxOffsetX) / tile);
        int bottom = (int) Math.floor((y - maxOffsetY) / tile);
        int top = (int) Math.floor((y + height + maxOffsetY) / tile);
        for (int col = left; col <= right; col++) {
            for (int row = bottom; row <= top; row++) {
                float tx = col * tile, ty = row * tile;
                if (!world.hasTile(col, row) && world.containsBounds(tx, ty, tile, tile)) continue;
                addPlacement(placementXs, tx - width, x, maxOffsetX);
                addPlacement(placementXs, tx + tile, x, maxOffsetX);
                TileType type = world.getTileType(col, row);
                float underside = ty + (type == TileType.SLAB || type == TileType.UPPER_HALF
                        ? type.solidBottomFraction() * tile : 0);
                addPlacement(placementYs, underside - height, y, maxOffsetY);
                addPlacement(placementYs, ty + tile, y, maxOffsetY);
            }
        }
        float best = Float.POSITIVE_INFINITY;
        for (int i = 0; i < placementXs.size; i++) {
            float cx = placementXs.get(i);
            for (int j = 0; j < placementYs.size; j++) {
                float cy = placementYs.get(j);
                float dx = cx - x, dy = cy - y, distance = dx * dx + dy * dy;
                if (distance >= best || !canOccupy(cx, cy, width, height)) continue;
                best = distance;
                result.set(cx, cy);
            }
        }
        return best < Float.POSITIVE_INFINITY;
    }

    private void addPlacement(FloatArray candidates, float value, float origin, float maxOffset) {
        if (Math.abs(value - origin) > maxOffset + BUBBLE_TERRAIN_EDGE_EPSILON) return;
        for (int i = 0; i < candidates.size; i++) {
            if (Math.abs(candidates.get(i) - value) < BUBBLE_TERRAIN_EDGE_EPSILON) return;
        }
        candidates.add(value);
    }

    public boolean canTravel(float x, float y, float width, float height, float dx, float dy) {
        // Each sample advances at most half a tile, including the initial footprint.
        int steps = Math.max(1, (int) Math.ceil(Math.max(Math.abs(dx), Math.abs(dy)) / (world.getTileSize() / 2f)));
        for (int i = 0; i <= steps; i++) {
            float fraction = i / (float) steps;
            if (!canOccupy(x + dx * fraction, y + dy * fraction, width, height)) return false;
        }
        return true;
    }

    public boolean connects(float x0, float y0, float x1, float y1) {
        int tileSize = world.getTileSize();
        int left = (int) Math.floor(Math.min(x0, x1) / tileSize);
        int right = (int) Math.floor(Math.max(x0, x1) / tileSize);
        int bottom = (int) Math.floor(Math.min(y0, y1) / tileSize);
        int top = (int) Math.floor(Math.max(y0, y1) / tileSize);
        for (int tx = left; tx <= right; tx++) {
            for (int ty = bottom; ty <= top; ty++) {
                if (!world.hasTile(tx, ty)) continue;
                TileType type = world.getTileType(tx, ty);
                boolean slab = type == TileType.SLAB;
                float bottomFraction = type == TileType.UPPER_HALF ? type.solidBottomFraction()
                        : slab ? 1f : 0f;
                if (intersectsTile(x0, y0, x1 - x0, y1 - y0, tx * tileSize,
                        (ty + bottomFraction) * tileSize,
                        tileSize, slab ? 0 : (1f - bottomFraction) * tileSize)) return false;
            }
        }
        return true;
    }

    private boolean intersectsTile(float x, float y, float dx, float dy, float left, float bottom,
                                   float width, float height) {
        float enter = 0;
        float exit = 1;
        if (dx == 0) {
            if (x <= left || x >= left + width) return false;
        } else {
            float t0 = (left - x) / dx;
            float t1 = (left + width - x) / dx;
            enter = Math.max(enter, Math.min(t0, t1));
            exit = Math.min(exit, Math.max(t0, t1));
        }
        if (dy == 0) {
            if (height == 0) return y == bottom && enter <= exit;
            if (y <= bottom || y >= bottom + height) return false;
        } else {
            float t0 = (bottom - y) / dy;
            float t1 = (bottom + height - y) / dy;
            enter = Math.max(enter, Math.min(t0, t1));
            exit = Math.min(exit, Math.max(t0, t1));
        }
        return enter <= exit;
    }
}
