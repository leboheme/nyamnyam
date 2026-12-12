package com.aramirezochoa.nyamnyam.screen.game.room;

import com.badlogic.gdx.utils.Array;

import java.util.Arrays;
import java.util.EnumMap;

/** Mutable room cells with collision types cached and refreshed when a cell changes. */
public class RoomInstance {
    private static final float VERTICAL_LEDGE_THICKNESS_IN_TILES = 0.1f;
    private static final float HORIZONTAL_LEDGE_THICKNESS_IN_TILES = 0.2f;
    private static final RoomLedge[] NO_LEDGES = new RoomLedge[0];
    private static final RoomLowGapEdge[] NO_LOW_GAP_EDGES = new RoomLowGapEdge[0];
    private static final AirJumpSupport LEFT_AIR_JUMP = new AirJumpSupport(RoomLedge.Side.LEFT, null);
    private static final AirJumpSupport RIGHT_AIR_JUMP = new AirJumpSupport(RoomLedge.Side.RIGHT, null);
    private static final AirJumpSupport TOP_AIR_JUMP = new AirJumpSupport(RoomLedge.Side.TOP, null);

    /** The terrain edge's orientation, plus its bounds when a slab needs horizontal alignment. */
    public record AirJumpSupport(RoomLedge.Side side, RoomLedge slabEdge) { }

    private final int width;
    private final int height;
    private final int tileSize;
    private final RoomMaterial[][] materials;
    private final boolean[][] playableCells;
    private final TileType[][] collisionTypes;
    private final RoomLedge[][][] ledges;
    private final RoomLowGapEdge[][][] lowGapEdges;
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
        ledges = new RoomLedge[height][width][];
        lowGapEdges = new RoomLowGapEdge[height][width][];
        for (int y = 0; y < height; y++) {
            System.arraycopy(sourceMaterials[y], 0, materials[y], 0, width);
        }
        rebuildCollisionCache();
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                refreshLedgeAt(x, y);
                refreshLowGapEdgesAt(x, y);
            }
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
    public Iterable<RoomLedge> getLedgesAt(int x, int y) {
        checkCoordinates(x, y);
        return Arrays.asList(ledges[y][x]);
    }

    /** Exposed passage lips on the supporting cell; independent of actor movement. */
    public Iterable<RoomLowGapEdge> getLowGapEdgesAt(int x, int y) {
        checkCoordinates(x, y);
        return Arrays.asList(lowGapEdges[y][x]);
    }

    /** Inspect cells whose edge strips can touch the terrain body. */
    public AirJumpSupport findAirJumpSupport(float x, float y, float bodyWidth, float bodyHeight,
                                            boolean towardRight) {
        float right = x + bodyWidth;
        float top = y + bodyHeight;
        float sideWidth = bodyWidth * 0.35f;
        float thickness = tileSize * VERTICAL_LEDGE_THICKNESS_IN_TILES;
        int firstCol = Math.max(0, (int) Math.ceil((x - thickness) / tileSize) - 2);
        int lastCol = Math.min(width - 1, (int) Math.floor((right + thickness) / tileSize) - 1);
        int firstY = Math.max(1, (int) Math.floor(y / tileSize));
        int lastY = Math.min(height, (int) Math.floor(top / tileSize));
        for (int gridY = firstY; gridY <= lastY; gridY++) {
            int row = height - gridY;
            for (int col = firstCol; col <= lastCol; col++) {
                for (RoomLedge edge : ledges[row][col]) {
                    boolean touches = switch (edge.side()) {
                        case TOP -> edge.touches(x, y, right, top);
                        case LEFT -> towardRight && edge.touches(right - sideWidth, y, right, top);
                        case RIGHT -> !towardRight && edge.touches(x, y, x + sideWidth, top);
                    };
                    if (touches) {
                        if (materials[row][col] == RoomMaterial.SLAB) return new AirJumpSupport(edge.side(), edge);
                        return switch (edge.side()) {
                            case LEFT -> LEFT_AIR_JUMP;
                            case RIGHT -> RIGHT_AIR_JUMP;
                            case TOP -> TOP_AIR_JUMP;
                        };
                    }
                }
            }
        }
        return null;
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
        refreshLedgeAt(x - 1, y + 1);
        refreshLedgeAt(x + 1, y + 1);
        refreshLowGapEdgesAt(x, y);
        refreshLowGapEdgesAt(x - 1, y);
        refreshLowGapEdgesAt(x + 1, y);
        refreshLowGapEdgesAt(x, y + 1);
        refreshLowGapEdgesAt(x - 1, y + 1);
        refreshLowGapEdgesAt(x + 1, y + 1);
    }

    private void refreshLowGapEdgesAt(int x, int y) {
        if (x < 0 || x >= width || y < 0 || y >= height) return;
        lowGapEdges[y][x] = NO_LOW_GAP_EDGES;
        boolean left = isLowGapSide(x, y, -1);
        boolean right = isLowGapSide(x, y, 1);
        if (!left && !right) return;
        float tileLeft = (x + 1) * tileSize;
        float supportY = (height - y + 1) * tileSize;
        RoomLowGapEdge[] edges = new RoomLowGapEdge[left && right ? 2 : 1];
        if (left) edges[0] = new RoomLowGapEdge(RoomLowGapEdge.Side.LEFT, tileLeft, supportY);
        if (right) edges[edges.length - 1] = new RoomLowGapEdge(RoomLowGapEdge.Side.RIGHT,
                tileLeft + tileSize, supportY);
        lowGapEdges[y][x] = edges;
    }

    private boolean isLowGapSide(int x, int y, int side) {
        if (x < 0 || x >= width || y <= 0 || y >= height) return false;
        RoomMaterial support = materials[y][x];
        return (support == RoomMaterial.SOLID || support == RoomMaterial.SLAB)
                && materials[y - 1][x] == RoomMaterial.UPPER_HALF
                && isEmptyPlayable(x + side, y) && isEmptyPlayable(x + side, y - 1);
    }

    private void refreshLedgeAt(int x, int y) {
        if (x < 0 || x >= width || y < 0 || y >= height) return;
        RoomMaterial material = materials[y][x];
        ledges[y][x] = NO_LEDGES;
        float tileLeft = (x + 1) * tileSize;
        float tileBottom = (height - y) * tileSize;
        if (material == RoomMaterial.PLATFORM) {
            float thickness = tileSize * HORIZONTAL_LEDGE_THICKNESS_IN_TILES;
            ledges[y][x] = new RoomLedge[] {
                    new RoomLedge(RoomLedge.Side.TOP,
                            tileLeft, tileBottom + tileSize - thickness, tileSize, thickness)
            };
        } else if (material == RoomMaterial.SLAB
                || ((material == RoomMaterial.SOLID || material == RoomMaterial.UPPER_HALF)
                        && isEmptyPlayable(x, y - 1))) {
            float thickness = tileSize * VERTICAL_LEDGE_THICKNESS_IN_TILES;
            float edgeBottom = material == RoomMaterial.UPPER_HALF ? tileBottom + tileSize / 2f : tileBottom;
            float edgeHeight = material == RoomMaterial.UPPER_HALF ? tileSize / 2f : tileSize;
            boolean left = isOpenLedgeSide(material, x - 1, y)
                    && !isLowGapSide(x, material == RoomMaterial.UPPER_HALF ? y + 1 : y, -1);
            boolean right = isOpenLedgeSide(material, x + 1, y)
                    && !isLowGapSide(x, material == RoomMaterial.UPPER_HALF ? y + 1 : y, 1);
            if (!left && !right) return;
            RoomLedge[] edges = new RoomLedge[left && right ? 2 : 1];
            if (left) edges[0] = new RoomLedge(RoomLedge.Side.LEFT,
                    tileLeft - thickness, edgeBottom, thickness, edgeHeight);
            if (right) edges[edges.length - 1] = new RoomLedge(RoomLedge.Side.RIGHT,
                    tileLeft + tileSize, edgeBottom, thickness, edgeHeight);
            ledges[y][x] = edges;
        }
    }

    private boolean isOpenLedgeSide(RoomMaterial material, int x, int y) {
        return isEmptyPlayable(x, y)
                && (material != RoomMaterial.SLAB || y == 0 || materials[y - 1][x] != RoomMaterial.SOLID);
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
