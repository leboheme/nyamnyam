package com.aramirezochoa.nyamnyam.screen.game.run;

import com.aramirezochoa.nyamnyam.screen.game.room.CollisionWorld;
import com.aramirezochoa.nyamnyam.screen.game.room.TileType;
import com.aramirezochoa.nyamnyam.screen.game.room.TerrainCollisionProfile;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.FloatArray;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.*;

/** Terrain clearance for bubble movement, shots and contact propagation. */
public class BubbleTerrain {
    private final CollisionWorld terrain;
    private final CollisionWorld world;
    private final TerrainCollisionProfile profile;
    private final FloatArray placementXs = new FloatArray(16);
    private final FloatArray placementYs = new FloatArray(16);

    public BubbleTerrain(CollisionWorld terrain) {
        this(terrain, TerrainCollisionProfile.FACES);
    }

    public BubbleTerrain(CollisionWorld terrain, TerrainCollisionProfile profile) {
        this.terrain = terrain;
        this.profile = profile;
        world = profile.view(terrain);
    }

    public BubbleTerrain withProfile(TerrainCollisionProfile profile) {
        return this.profile == profile ? this : new BubbleTerrain(terrain, profile);
    }

    public boolean canOccupy(float x, float y, float width, float height) {
        float tileSize = world.getTileSize();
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
                if (type.overlaps(x,y,width,height,tx*tileSize,ty*tileSize,tileSize)) return false;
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
        float tile = world.getTileSize();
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
                float underside = type.supportsTop() && !type.blocksFromBelow() ? ty + tile : ty;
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
        float tile=world.getTileSize();
        int steps=Math.max(1,(int)Math.ceil(Math.max(Math.abs(dx),Math.abs(dy))/(tile/2f)));
        for (int step=0;step<=steps;step++) {
            float cx=x+dx*step/steps, cy=y+dy*step/steps;
            if (!world.containsBounds(cx,cy,width,height)) return false;
            if (world.isEnclosed() && (cx < tile-BUBBLE_TERRAIN_EDGE_EPSILON
                    || cy < tile-BUBBLE_TERRAIN_EDGE_EPSILON
                    || cx+width > world.getWidth()-tile+BUBBLE_TERRAIN_EDGE_EPSILON
                    || cy+height > world.getHeight()-tile+BUBBLE_TERRAIN_EDGE_EPSILON)) return false;
        }
        int left=(int)Math.floor(Math.min(x,x+dx)/tile)-1;
        int right=(int)Math.floor((Math.max(x,x+dx)+width)/tile)+1;
        int bottom=(int)Math.floor(Math.min(y,y+dy)/tile)-1;
        int top=(int)Math.floor((Math.max(y,y+dy)+height)/tile)+1;
        for (int row=bottom;row<=top;row++) for (int col=left;col<=right;col++) {
            if (world.getTileType(col,row).crosses(x,y,width,height,dx,dy,col*tile,row*tile,tile)) return false;
        }
        return true;
    }

    public boolean connects(float x0, float y0, float x1, float y1) {
        float tileSize = world.getTileSize();
        int left = (int) Math.floor(Math.min(x0, x1) / tileSize);
        int right = (int) Math.floor(Math.max(x0, x1) / tileSize);
        int bottom = (int) Math.floor(Math.min(y0, y1) / tileSize);
        int top = (int) Math.floor(Math.max(y0, y1) / tileSize);
        for (int tx = left; tx <= right; tx++) {
            for (int ty = bottom; ty <= top; ty++) {
                if (!world.hasTile(tx, ty)) continue;
                TileType type = world.getTileType(tx, ty);
                float tileLeft=tx*tileSize, tileBottom=ty*tileSize;
                if (type == TileType.SOLID && intersectsTile(x0,y0,x1-x0,y1-y0,tileLeft,tileBottom,tileSize,tileSize)) return false;
                if (type.supportsTop() && intersectsTile(x0,y0,x1-x0,y1-y0,tileLeft,tileBottom+tileSize,tileSize,0)) return false;
                if (type.blocksFromLeft() && intersectsTile(x0,y0,x1-x0,y1-y0,tileLeft,tileBottom,0,tileSize)) return false;
                if (type.blocksFromRight() && intersectsTile(x0,y0,x1-x0,y1-y0,tileLeft+tileSize,tileBottom,0,tileSize)) return false;
            }
        }
        return true;
    }

    private boolean intersectsTile(float x, float y, float dx, float dy, float left, float bottom,
                                   float width, float height) {
        float enter = 0;
        float exit = 1;
        if (dx == 0) {
            if (width == 0) { if (x != left) return false; }
            else if (x <= left || x >= left + width) return false;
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
