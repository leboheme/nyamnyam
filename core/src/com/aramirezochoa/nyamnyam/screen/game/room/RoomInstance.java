package com.aramirezochoa.nyamnyam.screen.game.room;

import java.util.EnumMap;
import com.badlogic.gdx.utils.Array;

import static com.aramirezochoa.nyamnyam.Constant.COLLISION_EPSILON;

/** Mutable room cells with collision types cached and refreshed when a cell changes. */
public class RoomInstance {
    private final int width;
    private final int height;
    private final int tileSize;
    private final RoomMaterial[][] materials;
    private final boolean[][] playableCells;
    private final TileType[][] collisionTypes;
    private final RoomLedge[][] ledges;
    private final RoomLayout layout;
    private boolean combatCleared;
    private final Array<RoomAttractor> attractors;
    private final Array<RoomModule> footprint;
    private final Array<RoomConnector> connectors;
    private final Array<RoomPortal> portals;
    private final Array<RoomBubbleEmitter> bubbleEmitters;
    private final EnumMap<RoomMaterial, RoomAppearance> appearances = new EnumMap<RoomMaterial, RoomAppearance>(RoomMaterial.class);

    RoomInstance(int width, int height, int tileSize, RoomMaterial[][] sourceMaterials, RoomLayout layout,
                 Array<RoomAttractor> attractors, Array<RoomModule> footprint, Array<RoomConnector> connectors,
                 boolean[][] playableCells, Array<RoomPortal> portals, Array<RoomBubbleEmitter> bubbleEmitters) {
        this.width = width;
        this.height = height;
        this.tileSize = tileSize;
        this.layout = layout;
        this.attractors = attractors;
        this.footprint = footprint;
        this.connectors = connectors;
        this.playableCells = playableCells;
        this.portals = portals;
        this.bubbleEmitters = bubbleEmitters;
        materials = new RoomMaterial[height][width];
        collisionTypes = new TileType[height][width];
        ledges = new RoomLedge[height][width];
        for (int y = 0; y < height; y++) {
            System.arraycopy(sourceMaterials[y], 0, materials[y], 0, width);
        }
        rebuildCollisionCache();
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) refreshLedgeAt(x, y);
        }
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }

    public int getTileSize() {
        return tileSize;
    }

    /** Combat completion does not itself decide whether this room's exits are open. */
    public boolean isCombatCleared() { return combatCleared; }

    public void markCombatCleared() { combatCleared = true; }

    public RoomLayout getLayout() {
        return layout;
    }

    public Array<RoomAttractor> getAttractors() { return attractors; }

    public Array<RoomModule> getFootprint() { return footprint; }

    public Array<RoomConnector> getConnectors() { return connectors; }

    public Array<RoomBubbleEmitter> getBubbleEmitters() { return bubbleEmitters; }

    public Array<RoomPortal> getPortals() { return portals; }

    /** Membership in the room area; terrain collision is queried separately. */
    public boolean isPlayableAt(int x, int y) {
        checkCoordinates(x, y);
        return playableCells[y][x];
    }

    public RoomMaterial getMaterialAt(int x, int y) {
        checkCoordinates(x, y);
        return materials[y][x];
    }

    public TileType getCollisionTypeAt(int x, int y) {
        checkCoordinates(x, y);
        return collisionTypes[y][x];
    }

    /** Derived room geometry; independent of any character's size or climbing capability. */
    public RoomLedge getLedgeAt(int x, int y) {
        checkCoordinates(x, y);
        return ledges[y][x];
    }

    /** Inspect only cells touching the terrain body, including exact contact at either side. */
    public boolean supportsAirJump(float x, float y, float bodyWidth, float bodyHeight) {
        float right = x + bodyWidth;
        float top = y + bodyHeight;
        int firstCol = Math.max(0, (int) Math.floor((x - COLLISION_EPSILON) / tileSize) - 1);
        int lastCol = Math.min(width - 1, (int) Math.floor((right + COLLISION_EPSILON) / tileSize) - 1);
        int firstY = Math.max(1, (int) Math.floor(y / tileSize));
        int lastY = Math.min(height, (int) Math.ceil(top / tileSize) - 1);
        for (int gridY = firstY; gridY <= lastY; gridY++) {
            int row = height - gridY;
            for (int col = firstCol; col <= lastCol; col++) {
                float tileLeft = (col + 1) * tileSize;
                float tileRight = tileLeft + tileSize;
                if (materials[row][col] == RoomMaterial.REBOUND && right > tileLeft && x < tileRight) return true;
                RoomLedge edge = ledges[row][col];
                if (edge == null) continue;
                if (edge.hasLeft() && x < tileLeft && right >= tileLeft - COLLISION_EPSILON) return true;
                if (edge.hasRight() && right > tileRight && x <= tileRight + COLLISION_EPSILON) return true;
            }
        }
        return false;
    }

    public void setAppearance(RoomMaterial material, RoomAppearance appearance) {
        if (material == null || appearance == null) {
            throw new IllegalArgumentException("Material and appearance are required");
        }
        appearances.put(material, appearance);
    }

    public RoomAppearance getBoundaryAppearance() { return appearances.get(RoomMaterial.SOLID); }

    public RoomAppearance getAppearanceAt(int x, int y) {
        RoomMaterial material = getMaterialAt(x, y);
        return material == null ? null : appearances.containsKey(material)
                ? appearances.get(material) : getBoundaryAppearance();
    }

    /** Use a null material to make the cell empty. */
    public void setMaterialAt(int x, int y, RoomMaterial material) {
        checkCoordinates(x, y);
        if (!playableCells[y][x] && material != null) {
            throw new IllegalArgumentException("Cannot place material outside the playable room area");
        }
        materials[y][x] = material;

        refreshCollisionAt(x, y);
        refreshLedgeAt(x, y);
        refreshLedgeAt(x - 1, y);
        refreshLedgeAt(x + 1, y);
        refreshLedgeAt(x, y + 1);
    }

    private void refreshLedgeAt(int x, int y) {
        if (x < 0 || x >= width || y < 0 || y >= height) return;
        boolean top = materials[y][x] == RoomMaterial.SOLID && isEmptyPlayable(x, y - 1);
        boolean left = top && isEmptyPlayable(x - 1, y);
        boolean right = top && isEmptyPlayable(x + 1, y);
        ledges[y][x] = left || right
                ? (left && right ? RoomLedge.BOTH : left ? RoomLedge.LEFT : RoomLedge.RIGHT)
                : null;
    }

    private boolean isEmptyPlayable(int x, int y) {
        return x >= 0 && x < width && y >= 0 && y < height
                && playableCells[y][x] && collisionTypes[y][x] == TileType.NO_BLOCK;
    }

    private void rebuildCollisionCache() {
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                refreshCollisionAt(x, y);
            }
        }
    }

    private void refreshCollisionAt(int x, int y) {
        if (x < 0 || x >= width || y < 0 || y >= height) {
            return;
        }
        RoomMaterial material = materials[y][x];
        if (material == null) {
            collisionTypes[y][x] = TileType.NO_BLOCK;
            return;
        }

        collisionTypes[y][x] = material.getCollisionType();
    }

    private void checkCoordinates(int x, int y) {
        if (x < 0 || x >= width || y < 0 || y >= height) {
            throw new IndexOutOfBoundsException("Room cell outside bounds: " + x + ", " + y);
        }
    }
}
