package com.aramirezochoa.nyamnyam.screen.game.run.ai;

import com.aramirezochoa.nyamnyam.screen.game.room.CollisionWorld;
import com.aramirezochoa.nyamnyam.screen.game.room.TileType;
import com.aramirezochoa.nyamnyam.screen.game.run.BubbleTerrain;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Actor;
import com.aramirezochoa.nyamnyam.screen.game.run.creatures.CreatureComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.creatures.CreatureType;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Array;

import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.WeakHashMap;

import static com.aramirezochoa.nyamnyam.Constant.COLLISION_EPSILON;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.FLY_NEIGHBOR_RADIUS;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.FLY_SEPARATION_FACTOR;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.FLY_TILE_POINT_SPREAD;

/** Room-local directed flight graph, cached by body size and collision revision. */
public final class AirNavigation {
    private record BodySize(float width, float height) { }

    /** Read-only view of the actual cached graph for the debug renderer. */
    public interface GraphVisitor {
        void node(float x, float y);
        void edge(float x, float y, float nextX, float nextY);
    }

    private final CollisionWorld terrain;
    private static final int CACHED_DESTINATIONS = 16;

    private static final class Pursuit {
        final long id;
        final Vector2 lastTarget = new Vector2();
        final Vector2 waypoint = new Vector2();
        boolean hasLastTarget;
        boolean arriving;
        Graph graph;
        int destination = -1;
        int sourceNode = -1;
        int nextNode = -1;

        Pursuit(long id) { this.id = id; }
    }

    private final BubbleTerrain clearance;
    private final BubbleTerrain physicalClearance;
    private final Map<Actor, Pursuit> pursuits = new WeakHashMap<>();
    private final Map<BodySize, Graph> graphs = new HashMap<>();
    private long revision = Long.MIN_VALUE;

    public AirNavigation(CollisionWorld terrain) {
        this.terrain = terrain;
        clearance = new BubbleTerrain(new FlightCollisionWorld(terrain));
        physicalClearance = new BubbleTerrain(terrain);
    }

    /** Returns the next preferred flight point and remembers the last reachable player position per actor. */
    public boolean nextWaypoint(Actor observer, Rectangle target, Vector2 output) {
        Rectangle body = observer.getCollision().bounds;
        BodySize size = new BodySize(body.width, body.height);
        Graph graph = graph(size);
        float x = body.x + body.width / 2, y = body.y + body.height / 2;
        Pursuit pursuit = pursuits.computeIfAbsent(observer, ignored -> new Pursuit(observer.getId()));
        pursuit.arriving = false;
        if (!canOccupy(size, x, y)) {
            pursuit.nextNode = -1;
            return graph.recoveryWaypoint(body, output, true);
        }
        if (target != null) {
            float targetX = target.x + target.width / 2, targetY = target.y + target.height / 2;
            if (graph.waypoint(x, y, targetX, targetY, pursuit, output)) {
                pursuit.lastTarget.set(targetX, targetY);
                pursuit.hasLastTarget = true;
                return true;
            }
        }
        return pursuit.hasLastTarget && graph.waypoint(x, y, pursuit.lastTarget.x,
                pursuit.lastTarget.y, pursuit, output);
    }

    /** Adjusts only the observer's velocity, keeping terrain clearance and forward progress. */
    public void steerMovement(Actor observer, Array<Actor> actors, Vector2 desired, float dt,
                              float maxSpeed, Vector2 output) {
        Rectangle body = observer.getCollision().bounds;
        BodySize size = new BodySize(body.width, body.height);
        float x = body.x + body.width / 2, y = body.y + body.height / 2;
        float forwardX = desired.x, forwardY = desired.y;
        output.set(desired).limit(maxSpeed);
        if (dt <= 0 || !canOccupy(size, x, y)) return; // Let the recovery waypoint take priority.

        Pursuit pursuit = pursuits.get(observer);
        boolean arriving = pursuit != null && pursuit.arriving;
        if (arriving) {
            // Near the final target, soften attraction so the group can spread around it.
            float distance = pursuit.lastTarget.dst(x, y);
            output.limit(maxSpeed * Math.min(1, distance / FLY_NEIGHBOR_RADIUS));
            forwardX = output.x;
            forwardY = output.y;
        }
        float forwardLength = (float) Math.sqrt(forwardX * forwardX + forwardY * forwardY);
        float nx = forwardLength > COLLISION_EPSILON ? forwardX / forwardLength : 0;
        float ny = forwardLength > COLLISION_EPSILON ? forwardY / forwardLength : 0;
        float separationX = 0, separationY = 0;
        for (int i = 0; i < actors.size; i++) {
            Actor other = actors.get(i);
            if (other == observer || !other.getLifecycle().isActive() || !other.getCollision().active) continue;
            CreatureComponent creature = other.getComponent(CreatureComponent.class);
            if (creature == null || !isFly(creature.getType())) continue;
            Rectangle neighbor = other.getCollision().bounds;
            float dx = x - neighbor.x - neighbor.width / 2;
            float dy = y - neighbor.y - neighbor.height / 2;
            float distance2 = dx * dx + dy * dy;
            if (distance2 >= FLY_NEIGHBOR_RADIUS * FLY_NEIGHBOR_RADIUS) continue;
            float distance = (float) Math.sqrt(distance2);
            float weight = 1 - distance / FLY_NEIGHBOR_RADIUS;
            if (distance > COLLISION_EPSILON) {
                separationX += dx / distance * weight;
                separationY += dy / distance * weight;
                if (dx * nx + dy * ny < 0 && Math.abs(-dx * ny + dy * nx) < distance * 0.25f) {
                    // A neighbor straight ahead needs a lateral escape, even when radial repulsion is parallel.
                    float side = -dx * ny + dy * nx;
                    if (Math.abs(side) <= COLLISION_EPSILON) {
                        side = (mix(observer.getId() ^ other.getId()) & 1) == 0 ? 1 : -1;
                    }
                    separationX -= ny * Math.signum(side) * weight;
                    separationY += nx * Math.signum(side) * weight;
                }
            } else {
                // An identical spawn position still gives each member an opposing direction.
                long low = Math.min(observer.getId(), other.getId());
                long high = Math.max(observer.getId(), other.getId());
                float angle = unit(mix(low ^ mix(high))) * 2 * (float) Math.PI;
                float sign = observer.getId() == low ? 1 : -1;
                separationX += (float) Math.cos(angle) * sign;
                separationY += (float) Math.sin(angle) * sign;
            }
        }
        float separationLength = (float) Math.sqrt(separationX * separationX + separationY * separationY);
        float factor = maxSpeed * FLY_SEPARATION_FACTOR / Math.max(1, separationLength);
        output.add(separationX * factor, separationY * factor);

        if (!arriving && forwardLength > COLLISION_EPSILON) {
            // Avoid getting held in place by a neighbor directly in the path.
            float progress = output.x * nx + output.y * ny;
            float missing = forwardLength * 0.5f - progress;
            if (missing > 0) output.add(nx * missing, ny * missing);
        }
        output.limit(maxSpeed);
        if (canStep(size, x, y, output.x * dt, output.y * dt)) return;

        // If avoidance would enter terrain, try the original route before sliding along a free axis.
        if (forwardLength > COLLISION_EPSILON) {
            output.set(forwardX, forwardY).limit(maxSpeed);
            if (canStep(size, x, y, output.x * dt, output.y * dt)) return;
        }
        if (Math.abs(output.x) >= Math.abs(output.y)) {
            if (canStep(size, x, y, output.x * dt, 0)) { output.y = 0; return; }
            if (canStep(size, x, y, 0, output.y * dt)) { output.x = 0; return; }
        } else {
            if (canStep(size, x, y, 0, output.y * dt)) { output.x = 0; return; }
            if (canStep(size, x, y, output.x * dt, 0)) { output.y = 0; return; }
        }
        output.setZero();
    }

    private boolean canStep(BodySize size, float x, float y, float dx, float dy) {
        return canTravel(size, x, y, x + dx, y) && canTravel(size, x + dx, y, x + dx, y + dy);
    }

    private static boolean isFly(CreatureType type) {
        return type == CreatureType.FLY_BLACK || type == CreatureType.FLY_GREEN || type == CreatureType.FLY_RED;
    }

    private static long mix(long value) {
        value = (value ^ (value >>> 30)) * 0xBF58476D1CE4E5B9L;
        value = (value ^ (value >>> 27)) * 0x94D049BB133111EBL;
        return value ^ (value >>> 31);
    }

    private static float unit(long value) {
        return (value >>> 40) / (float) (1L << 24);
    }

    /** Repairs a body embedded in terrain only when ordinary movement cannot reach any free node. */
    public boolean embeddedPosition(Rectangle body, Vector2 output) {
        BodySize size = new BodySize(body.width, body.height);
        if (canOccupy(size, body.x + body.width / 2, body.y + body.height / 2)) return false;
        Graph graph = graph(size);
        return !graph.recoveryWaypoint(body, output, true) && graph.recoveryWaypoint(body, output, false);
    }

    public void visitGraph(float width, float height, GraphVisitor visitor) {
        graph(new BodySize(width, height)).visit(visitor);
    }

    private Graph graph(BodySize size) {
        long currentRevision = terrain.getCollisionRevision();
        if (revision != currentRevision) {
            graphs.clear();
            revision = currentRevision;
        }
        return graphs.computeIfAbsent(size, Graph::new);
    }

    private boolean canOccupy(BodySize size, float x, float y) {
        return clearance.canOccupy(x - size.width / 2, y - size.height / 2, size.width, size.height);
    }

    private boolean canTravel(BodySize size, float x, float y, float toX, float toY) {
        return canOccupy(size, toX, toY) && clearance.canTravel(x - size.width / 2, y - size.height / 2,
                size.width, size.height, toX - x, toY - y);
    }

    /** Flight navigation treats every authored collision face as an occupied cell. */
    private record FlightCollisionWorld(CollisionWorld terrain) implements CollisionWorld {
        @Override public float getTileSize() { return terrain.getTileSize(); }
        @Override public float getWidth() { return terrain.getWidth(); }
        @Override public float getHeight() { return terrain.getHeight(); }
        @Override public boolean isEnclosed() { return terrain.isEnclosed(); }
        @Override public long getCollisionRevision() { return terrain.getCollisionRevision(); }
        @Override public boolean hasTile(int x, int y) { return getTileType(x, y) != TileType.NO_BLOCK; }
        @Override public TileType getTileType(int x, int y) {
            return terrain.getTileType(x, y) == TileType.NO_BLOCK ? TileType.NO_BLOCK : TileType.SOLID;
        }
        @Override public boolean containsBounds(float x, float y, float width, float height) {
            return terrain.containsBounds(x, y, width, height);
        }
    }

    private final class Graph {
        private final BodySize size;
        private final float tile = terrain.getTileSize();
        private final int columns = Math.round(terrain.getWidth() / tile);
        private final int rows = Math.round(terrain.getHeight() / tile);
        private final boolean[] free = new boolean[columns * rows];
        private final int[][] edges = new int[columns * rows][];
        private final Map<Integer, int[]> distances = new LinkedHashMap<>(16, 0.75f, true) {
            @Override protected boolean removeEldestEntry(Map.Entry<Integer, int[]> eldest) {
                return size() > CACHED_DESTINATIONS;
            }
        };

        private Graph(BodySize size) {
            this.size = size;
            for (int i = 0; i < free.length; i++) free[i] = canOccupy(size, x(i), y(i));
            for (int i = 0; i < free.length; i++) {
                if (!free[i]) continue;
                int col = i % columns, row = i / columns;
                int[] adjacent = new int[4];
                int count = 0;
                if (col > 0 && connects(i, i - 1)) adjacent[count++] = i - 1;
                if (col + 1 < columns && connects(i, i + 1)) adjacent[count++] = i + 1;
                if (row > 0 && connects(i, i - columns)) adjacent[count++] = i - columns;
                if (row + 1 < rows && connects(i, i + columns)) adjacent[count++] = i + columns;
                edges[i] = Arrays.copyOf(adjacent, count);
            }
        }

        private void visit(GraphVisitor visitor) {
            for (int i = 0; i < free.length; i++) {
                if (!free[i]) continue;
                for (int next : edges[i]) {
                    if (next > i) visitor.edge(x(i), y(i), x(next), y(next));
                }
            }
            for (int i = 0; i < free.length; i++) {
                if (free[i]) visitor.node(x(i), y(i));
            }
        }

        private boolean connects(int from, int to) {
            return free[to] && canTravel(size, x(from), y(from), x(to), y(to));
        }

        private float x(int node) { return (node % columns + 0.5f) * tile; }
        private float y(int node) { return (node / columns + 0.5f) * tile; }

        private int[] nearby(float x, float y) {
            int[] nodes = new int[9];
            int count = 0;
            int centerCol = (int) Math.floor(x / tile), centerRow = (int) Math.floor(y / tile);
            for (int row = Math.max(0, centerRow - 1); row <= Math.min(rows - 1, centerRow + 1); row++) {
                for (int col = Math.max(0, centerCol - 1); col <= Math.min(columns - 1, centerCol + 1); col++) {
                    int node = row * columns + col;
                    if (free[node]) nodes[count++] = node;
                }
            }
            return Arrays.copyOf(nodes, count);
        }

        private int nodeAt(float x, float y) {
            int col = (int) Math.floor(x / tile), row = (int) Math.floor(y / tile);
            return col >= 0 && col < columns && row >= 0 && row < rows ? row * columns + col : -1;
        }

        private int[] distancesTo(int destination) {
            return distances.computeIfAbsent(destination, node -> {
                int[] distance = new int[free.length];
                Arrays.fill(distance, -1);
                int[] queue = new int[free.length];
                int tail = 0;
                queue[tail++] = node;
                distance[node] = 0;
                for (int head = 0; head < tail; head++) {
                    int current = queue[head];
                    for (int next : edges[current]) {
                        if (distance[next] >= 0) continue;
                        distance[next] = distance[current] + 1;
                        queue[tail++] = next;
                    }
                }
                return distance;
            });
        }

        private void preferredPoint(int node, Pursuit pursuit, Vector2 output) {
            long seed = mix(pursuit.id ^ (0x9E3779B97F4A7C15L * (node + 1L)));
            float marginX = Math.max(0, (tile - size.width) / 2 - COLLISION_EPSILON);
            float marginY = Math.max(0, (tile - size.height) / 2 - COLLISION_EPSILON);
            output.set(x(node) + (2 * unit(seed) - 1) * marginX * FLY_TILE_POINT_SPREAD,
                    y(node) + (2 * unit(mix(seed)) - 1) * marginY * FLY_TILE_POINT_SPREAD);
        }

        private boolean pointToward(int node, float fromX, float fromY, Pursuit pursuit, Vector2 output) {
            preferredPoint(node, pursuit, output);
            if (canTravel(size, fromX, fromY, output.x, output.y)) return true;
            output.set(x(node), y(node));
            return canTravel(size, fromX, fromY, output.x, output.y);
        }

        private boolean waypoint(float fromX, float fromY, float toX, float toY,
                                 Pursuit pursuit, Vector2 output) {
            int destination = nodeAt(toX, toY);
            if (destination < 0 || !free[destination] || !canOccupy(size, toX, toY)) return false;
            int current = nodeAt(fromX, fromY);
            if (destination == current && canTravel(size, fromX, fromY, toX, toY)) {
                pursuit.nextNode = -1;
                pursuit.arriving = true;
                output.set(toX, toY);
                return true;
            }
            int[] distance = distancesTo(destination);
            if (pursuit.graph == this && pursuit.destination == destination && pursuit.sourceNode == current
                    && pursuit.nextNode >= 0 && pursuit.nextNode != current
                    && canTravel(size, fromX, fromY, pursuit.waypoint.x, pursuit.waypoint.y)) {
                output.set(pursuit.waypoint);
                return true;
            }
            int next = -1;
            if (current >= 0 && free[current] && distance[current] > 0) {
                for (int adjacent : edges[current]) {
                    if (distance[adjacent] == distance[current] - 1
                            && pointToward(adjacent, fromX, fromY, pursuit, output)) {
                        next = adjacent;
                        break;
                    }
                }
            }
            if (next < 0) {
                // A body near a corner may need to align inside a free tile before taking an edge.
                float best = Float.POSITIVE_INFINITY;
                for (int node : nearby(fromX, fromY)) {
                    if (distance[node] < 0 || !canTravel(size, fromX, fromY, x(node), y(node))) continue;
                    float cost = distance[node] + (float) Math.sqrt(distanceSquared(node, fromX, fromY)) / tile;
                    if (cost < best) {
                        best = cost;
                        next = node;
                    }
                }
                if (next < 0) return false;
                if (next == current) output.set(x(next), y(next));
                else if (!pointToward(next, fromX, fromY, pursuit, output)) return false;
            }
            pursuit.graph = this;
            pursuit.destination = destination;
            pursuit.sourceNode = current;
            pursuit.nextNode = next;
            pursuit.waypoint.set(output);
            return true;
        }

        private boolean recoveryWaypoint(Rectangle body, Vector2 output, boolean requireTravel) {
            float fromX = body.x + body.width / 2, fromY = body.y + body.height / 2;
            float best = Float.POSITIVE_INFINITY;
            for (int node = 0; node < free.length; node++) {
                if (!free[node]) continue;
                float distance = distanceSquared(node, fromX, fromY);
                if (distance >= best) continue;
                if (requireTravel && !physicalClearance.canTravel(body.x, body.y, body.width, body.height,
                        x(node) - fromX, y(node) - fromY)) continue;
                best = distance;
                output.set(x(node), y(node));
            }
            return best < Float.POSITIVE_INFINITY;
        }

        private float distanceSquared(int node, float fromX, float fromY) {
            float dx = x(node) - fromX, dy = y(node) - fromY;
            return dx * dx + dy * dy;
        }
    }
}
