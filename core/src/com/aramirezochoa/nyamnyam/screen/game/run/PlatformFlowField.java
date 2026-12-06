package com.aramirezochoa.nyamnyam.screen.game.run;

import com.aramirezochoa.nyamnyam.screen.game.room.CollisionWorld;
import com.aramirezochoa.nyamnyam.screen.game.room.TerrainQueries;
import com.badlogic.gdx.math.Rectangle;

import java.util.Arrays;

/** Shortest walking paths to a grounded target for one terrain and body size. */
final class PlatformFlowField {
    private final int tile;
    private final int columns;
    private final int rows;
    private final float bodyWidth;
    private final boolean[] walkable;
    private final boolean[] connectsRight;
    private final int[] distance;
    private final int[] queue;
    private int goal = -1;

    PlatformFlowField(CollisionWorld terrain, float bodyWidth, float bodyHeight) {
        this.bodyWidth = bodyWidth;
        tile = terrain.getTileSize();
        columns = (int) (terrain.getWidth() / tile) - 2;
        rows = (int) (terrain.getHeight() / tile) - 2;
        walkable = new boolean[columns * rows];
        connectsRight = new boolean[walkable.length];
        distance = new int[walkable.length];
        queue = new int[walkable.length];
        Arrays.fill(distance, -1);

        for (int row = 0; row < rows; row++) {
            for (int column = 0; column < columns; column++) {
                float x = anchorX(column);
                float y = feetY(row);
                int cell = index(column, row);
                walkable[cell] = fits(terrain, column, row, bodyWidth, bodyHeight)
                        && TerrainQueries.hasSupportAt(terrain, x + bodyWidth / 2, y);
                if (column > 0) {
                    connectsRight[cell - 1] = walkable[cell - 1] && walkable[cell]
                            && fits(terrain, column - 1, row, bodyWidth + tile, bodyHeight);
                }
            }
        }
    }

    /** Updates the goal only when the target is on a different grounded cell. */
    void followGroundedTarget(Rectangle body) {
        int next = findGoal(body);
        if (goal == next) return;
        goal = next;
        Arrays.fill(distance, -1);
        if (goal < 0) return;

        int tail = 0;
        distance[goal] = 0;
        queue[tail++] = goal;
        for (int head = 0; head < tail; head++) {
            int cell = queue[head];
            if (cell % columns > 0 && connectsRight[cell - 1] && distance[cell - 1] < 0) {
                distance[cell - 1] = distance[cell] + 1;
                queue[tail++] = cell - 1;
            }
            if (connectsRight[cell] && distance[cell + 1] < 0) {
                distance[cell + 1] = distance[cell] + 1;
                queue[tail++] = cell + 1;
            }
        }
    }

    private int findGoal(Rectangle body) {
        int row = Math.round(body.y / tile) - 1;
        if (row < 0 || row >= rows) return -1;

        float right = body.x + body.width;
        float center = body.x + body.width / 2;
        int first = Math.max(0, (int) Math.floor((body.x - bodyWidth) / tile));
        int last = Math.min(columns - 1, (int) Math.ceil(right / tile) - 2);
        int nearest = -1;
        float bestDistance = Float.POSITIVE_INFINITY;
        for (int column = first; column <= last; column++) {
            float x = anchorX(column);
            if (!isWalkable(column, row) || x >= right || x + bodyWidth <= body.x) continue;
            float offset = Math.abs(x + bodyWidth / 2 - center);
            if (offset >= bestDistance) continue;
            bestDistance = offset;
            nearest = index(column, row);
        }
        return nearest;
    }

    int columns() { return columns; }
    int rows() { return rows; }
    int tileSize() { return tile; }
    float anchorX(int column) { return (column + 1) * tile; }
    float feetY(int row) { return (row + 1) * tile; }
    boolean isWalkable(int column, int row) { return walkable[index(column, row)]; }
    int distanceAt(int column, int row) { return distance[index(column, row)]; }

    int directionAt(int column, int row) {
        int cell = index(column, row);
        if (distance[cell] <= 0) return 0;
        return connectsRight[cell] && distance[cell + 1] == distance[cell] - 1 ? 1 : -1;
    }

    private boolean fits(CollisionWorld terrain, int column, int row, float width, float height) {
        if (!terrain.containsBounds(anchorX(column), feetY(row), width, height)) return false;
        int right = column + (int) Math.ceil(width / tile);
        int top = row + (int) Math.ceil(height / tile);
        for (int y = row + 1; y <= top; y++) {
            for (int x = column + 1; x <= right; x++) {
                if (terrain.getTileType(x, y).blocksFromBelow()) return false;
            }
        }
        return true;
    }

    private int index(int column, int row) { return row * columns + column; }
}
