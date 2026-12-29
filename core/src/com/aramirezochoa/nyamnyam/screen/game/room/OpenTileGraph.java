package com.aramirezochoa.nyamnyam.screen.game.room;

import java.util.Arrays;

/** Cardinal connections between open room tiles, shared by flight and blasts. */
public final class OpenTileGraph {
    private final CollisionWorld terrain;
    private final float tile;
    private final int columns, rows;
    private final int[][] edges;
    private long revision = Long.MIN_VALUE;

    public OpenTileGraph(CollisionWorld terrain) {
        this.terrain = TerrainCollisionProfile.SOLID_ONLY.view(terrain);
        tile = terrain.getTileSize();
        columns = Math.round(terrain.getWidth() / tile);
        rows = Math.round(terrain.getHeight() / tile);
        edges = new int[columns * rows][];
    }

    public long refresh() {
        long current = terrain.getCollisionRevision();
        if (revision == current) return revision;
        for (int node = 0; node < edges.length; node++) {
            int col = column(node), row = row(node);
            edges[node] = blocked(col, row) ? null : openNeighbors(col, row);
        }
        revision = current;
        return revision;
    }

    private boolean blocked(int col, int row) {
        return col < 0 || col >= columns || row < 0 || row >= rows || terrain.hasTile(col, row)
                || !terrain.containsBounds(col * tile, row * tile, tile, tile);
    }

    private int[] openNeighbors(int col, int row) {
        int[] adjacent = new int[4];
        int count = 0;
        if (!blocked(col - 1, row)) adjacent[count++] = row * columns + col - 1;
        if (!blocked(col + 1, row)) adjacent[count++] = row * columns + col + 1;
        if (!blocked(col, row - 1)) adjacent[count++] = (row - 1) * columns + col;
        if (!blocked(col, row + 1)) adjacent[count++] = (row + 1) * columns + col;
        return Arrays.copyOf(adjacent, count);
    }

    public int nodeAt(float x, float y) {
        int col = (int) Math.floor(x / tile), row = (int) Math.floor(y / tile);
        return nodeAt(col, row);
    }

    public int nodeAt(int col, int row) {
        return col >= 0 && col < columns && row >= 0 && row < rows ? row * columns + col : -1;
    }

    public int size() { return edges.length; }
    public int column(int node) { return node % columns; }
    public int row(int node) { return node / columns; }
    public float tileSize() { return tile; }
    public float x(int node) { return (column(node) + 0.5f) * tile; }
    public float y(int node) { return (row(node) + 0.5f) * tile; }
    public boolean isOpen(int node) { return node >= 0 && edges[node] != null; }
    public int neighborCount(int node) { return edges[node].length; }
    public int neighbor(int node, int index) { return edges[node][index]; }
}
