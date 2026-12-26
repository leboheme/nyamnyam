package com.aramirezochoa.nyamnyam.screen.game.room;

import com.badlogic.gdx.utils.Array;

import java.util.Arrays;
import java.util.EnumMap;

/** Mutable room cells with collision types cached and refreshed when a cell changes. */
public class RoomInstance {
    private static final RoomLedge[] NO_LEDGES = new RoomLedge[0];
    private static final AirJumpSupport LEFT_AIR_JUMP = new AirJumpSupport(RoomLedge.Side.LEFT);
    private static final AirJumpSupport RIGHT_AIR_JUMP = new AirJumpSupport(RoomLedge.Side.RIGHT);
    private static final AirJumpSupport TOP_AIR_JUMP = new AirJumpSupport(RoomLedge.Side.TOP);

    /** Physical edge orientation used by the player motor. */
    public record AirJumpSupport(RoomLedge.Side side) { }

    private final String terrainTheme;
    private final RoomVisualConfig visual;
    private final int width;
    private final int height;
    private final float tileSize;
    private final RoomMaterial[][] materials;
    private final boolean[][] playableCells;
    private final TileType[][] collisionTypes;
    private final TerrainRegistration[][] occupancy;
    private long collisionRevision;
    private final RoomLedge[][][] ledges;
    private final int[][] terrainBorders;
    private final RoomLayout layout;
    private final Array<BreakableBlockSpawn> breakableBlocks = new Array<>();
    private final Array<FireSpawn> fires = new Array<>();
    private final Array<GlassSpawn> glass = new Array<>();
    private final Array<ElectricPanelSpawn> electricPanels = new Array<>();
    private boolean combatCleared;
    private final Array<RoomAttractor> attractors;
    private final Array<RoomModule> footprint;
    private final Array<RoomConnector> connectors;
    private final Array<RoomPortal> portals;
    private final Array<RoomBubbleEmitter> bubbleEmitters;
    private final EnumMap<RoomMaterial, RoomAppearance> appearances = new EnumMap<RoomMaterial, RoomAppearance>(RoomMaterial.class);

    RoomInstance(int width, int height, float tileSize, RoomMaterial[][] sourceMaterials, RoomLayout layout,
                 Array<RoomAttractor> attractors, Array<RoomModule> footprint, Array<RoomConnector> connectors,
                 boolean[][] playableCells, Array<RoomPortal> portals, Array<RoomBubbleEmitter> bubbleEmitters, int[][] terrain, int[][] collision, String terrainTheme, RoomVisualConfig visual) {
        this.visual = visual;
        this.terrainTheme = terrainTheme;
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
        occupancy = new TerrainRegistration[height][width];
        ledges = new RoomLedge[height][width][];
        terrainBorders = new int[height][width];
        for (int y = 0; y < height; y++) {
            System.arraycopy(sourceMaterials[y], 0, materials[y], 0, width);
        }
        for (int y = 0; y < height; y++) for (int x = 0; x < width; x++) {
            terrainBorders[y][x] = terrain == null ? legacyBorderAt(x, y) : terrain[y][x];
            collisionTypes[y][x] = collision == null
                    ? legacyCollisionAt(x,y)
                    : TileType.fromMask(collision[y][x]);
        }
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                refreshLedgeAt(x, y);
            }
        }
    }

    public RoomVisualConfig getVisual() { return visual; }

    public String getTerrainTheme() { return terrainTheme; }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }

    public float getTileSize() {
        return tileSize;
    }

    /** Combat completion does not itself decide whether this room's exits are open. */
    public boolean isCombatCleared() { return combatCleared; }

    public void markCombatCleared() { combatCleared = true; }

    public Array<BreakableBlockSpawn> getBreakableBlocks() { return breakableBlocks; }
    public Array<FireSpawn> getFires() { return fires; }
    public Array<GlassSpawn> getGlass() { return glass; }
    public Array<ElectricPanelSpawn> getElectricPanels() { return electricPanels; }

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
        return occupancy[y][x] == null ? collisionTypes[y][x] : occupancy[y][x].type;
    }

    public long getCollisionRevision() { return collisionRevision; }

    /** Reserves one playable cell until its owner releases the registration. */
    public TerrainRegistration occupyCell(int x, int y, TileType type) {
        checkCoordinates(x, y);
        if (!playableCells[y][x] || type == null || type == TileType.NO_BLOCK || occupancy[y][x] != null)
            throw new IllegalArgumentException("Invalid terrain occupancy at " + x + "," + y);
        TerrainRegistration registration = new TerrainRegistration(x, y, type);
        occupancy[y][x] = registration;
        collisionChanged(x, y);
        return registration;
    }

    /** Exclusive, idempotently releasable ownership of one overlay cell. */
    public final class TerrainRegistration {
        private final int x, y;
        private final TileType type;

        private TerrainRegistration(int x, int y, TileType type) {
            this.x = x;
            this.y = y;
            this.type = type;
        }

        public void release() {
            if (occupancy[y][x] != this) return;
            occupancy[y][x] = null;
            collisionChanged(x, y);
        }
    }

    /** Derived room geometry; independent of any character's size or climbing capability. */
    public Iterable<RoomLedge> getLedgesAt(int x, int y) {
        checkCoordinates(x, y);
        return Arrays.asList(ledges[y][x]);
    }

    /** Inspect cells whose edge strips can touch the terrain body. */
    public AirJumpSupport findAirJumpSupport(float x, float y, float bodyWidth, float bodyHeight,
                                            boolean towardRight) {
        float right = x + bodyWidth;
        float top = y + bodyHeight;
        float sideWidth = bodyWidth * 0.35f;
        float thickness = tileSize / 2f;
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

    /** Visual terrain is independent from collision; -1 means no substrate. */
    public int getTerrainBorderAt(int x, int y) { checkCoordinates(x, y); return terrainBorders[y][x]; }

    public void setMaterialAt(int x, int y, RoomMaterial material) {
        checkCoordinates(x, y);
        if (!playableCells[y][x] && material != null) throw new IllegalArgumentException("Terrain outside room");
        materials[y][x] = material;
        terrainBorders[y][x] = material == null ? -1 : 0;
    }

    public void setCollisionTypeAt(int x, int y, TileType type) {
        checkCoordinates(x, y);
        if (type == null || (!playableCells[y][x] && type != TileType.NO_BLOCK))
            throw new IllegalArgumentException("Invalid collision cell");
        if (collisionTypes[y][x] == type) return;
        collisionTypes[y][x] = type;
        if (occupancy[y][x] == null) collisionChanged(x, y);
    }

    private void collisionChanged(int x, int y) {
        collisionRevision++;
        for (int row = y - 1; row <= y + 1; row++) for (int col = x - 1; col <= x + 1; col++)
            refreshLedgeAt(col, row);
    }

    /** Import old material grids once; the simulation only observes exposed physical faces. */
    private TileType legacyCollisionAt(int x, int y) {
        RoomMaterial material=materials[y][x];
        if (material==null || material==RoomMaterial.DEFAULT || material==RoomMaterial.REBOUND) return TileType.NO_BLOCK;
        if (material==RoomMaterial.PLATFORM || material==RoomMaterial.SLAB) return TileType.TOP;
        return TileType.fromMask((!legacySolidAt(x,y-1) ? 1 : 0)
                | (!legacySolidAt(x-1,y) ? 2 : 0) | (!legacySolidAt(x+1,y) ? 4 : 0));
    }

    private boolean legacySolidAt(int x, int y) {
        return x>=0 && y>=0 && x<width && y<height
                && (materials[y][x]==RoomMaterial.SOLID || materials[y][x]==RoomMaterial.UPPER_HALF);
    }

    private int legacyBorderAt(int x, int y) {
        if (materials[y][x] == null) return -1;
        return (!hasVisual(x,y-1) ? 1 : 0) | (!hasVisual(x+1,y) ? 2 : 0)
                | (!hasVisual(x,y+1) ? 4 : 0) | (!hasVisual(x-1,y) ? 8 : 0);
    }

    private boolean hasVisual(int x, int y) {
        return x >= 0 && y >= 0 && x < width && y < height && materials[y][x] != null;
    }

    private TileType faceAt(int x, int y) {
        return x < 0 || y < 0 || x >= width || y >= height ? TileType.NO_BLOCK : getCollisionTypeAt(x, y);
    }

    private void refreshLedgeAt(int x, int y) {
        if (x < 0 || x >= width || y < 0 || y >= height) return;
        TileType type = faceAt(x,y);
        ledges[y][x] = NO_LEDGES;
        if (!type.supportsTop()) return;
        float left = (x + 1) * tileSize;
        float bottom = (height - y) * tileSize;
        float sideWidth = tileSize / 2f;
        boolean sideLeft = type.blocksFromLeft();
        boolean sideRight = type.blocksFromRight();
        RoomLedge[] edges = new RoomLedge[1 + (sideLeft ? 1 : 0) + (sideRight ? 1 : 0)];
        int index = 0;
        // Keep lateral contacts ahead of TOP when the body touches both regions.
        if (sideLeft) edges[index++] = new RoomLedge(RoomLedge.Side.LEFT,
                left - sideWidth, bottom, sideWidth, tileSize);
        if (sideRight) edges[index++] = new RoomLedge(RoomLedge.Side.RIGHT,
                left + tileSize, bottom, sideWidth, tileSize);
        edges[index] = new RoomLedge(RoomLedge.Side.TOP, left, bottom, tileSize, tileSize);
        ledges[y][x] = edges;
    }

    private void checkCoordinates(int x, int y) {
        if (x < 0 || x >= width || y < 0 || y >= height) {
            throw new IndexOutOfBoundsException("Room cell outside bounds: " + x + ", " + y);
        }
    }
}
