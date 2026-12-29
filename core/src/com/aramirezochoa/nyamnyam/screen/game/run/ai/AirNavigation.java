package com.aramirezochoa.nyamnyam.screen.game.run.ai;

import com.aramirezochoa.nyamnyam.screen.game.room.TerrainQueries;
import com.aramirezochoa.nyamnyam.screen.game.room.CollisionWorld;
import com.aramirezochoa.nyamnyam.screen.game.room.OpenTileGraph;
import com.aramirezochoa.nyamnyam.screen.game.room.TerrainCollisionProfile;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Actor;
import com.aramirezochoa.nyamnyam.screen.game.run.creatures.CreatureComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.creatures.CreatureType;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Array;

import java.util.Arrays;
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

    private static final class Pursuit {
        final Vector2 arrivalTarget = new Vector2();
        boolean arriving;
    }

    private final OpenTileGraph graph;
    private final CollisionWorld clearance;
    private final CollisionWorld physicalClearance;
    private final Map<Actor, Pursuit> pursuits = new WeakHashMap<>();
    private final Vector2 lastTarget = new Vector2();
    private final int[] distance, next, queue;
    private int destination = -1;
    private long fieldRevision = Long.MIN_VALUE;

    public AirNavigation(CollisionWorld terrain, OpenTileGraph graph) {
        this.graph = graph;
        clearance = TerrainCollisionProfile.FULL_CELL.view(terrain);
        physicalClearance = terrain;
        distance = new int[graph.size()];
        next = new int[graph.size()];
        queue = new int[graph.size()];
    }

    /** Returns the next preferred flight point toward the latest player tile in the graph. */
    public boolean nextWaypoint(Actor observer, Rectangle target, Vector2 output) {
        long revision = graph.refresh();
        int targetNode = target == null ? -1 : graph.nodeAt(target.getX() + target.width / 2,
                target.getY() + target.height / 2);
        if (graph.isOpen(targetNode)) lastTarget.set(target.x + target.width / 2, target.y + target.height / 2);
        int goal = graph.isOpen(targetNode) ? targetNode : destination;
        if (goal != destination || revision != fieldRevision) rebuildField(goal, revision);

        Rectangle body = observer.getCollision().bounds;
        BodySize size = new BodySize(body.width, body.height);
        float x = body.x + body.width / 2, y = body.y + body.height / 2;
        Pursuit pursuit = pursuits.computeIfAbsent(observer, ignored -> new Pursuit());
        pursuit.arriving = false;
        int current = graph.nodeAt(x, y);
        if (!graph.isOpen(current) || !canOccupy(size, x, y)) return findRecoveryPoint(body, true, output);
        if (destination < 0 || distance[current] < 0) return false;

        if (canTravel(size, x, y, lastTarget.x, lastTarget.y)) {
            pursuit.arriving = current == destination;
            pursuit.arrivalTarget.set(lastTarget);
            output.set(lastTarget);
            return true;
        }

        int waypoint = next[current];
        if (waypoint >= 0 && pointToward(waypoint, size, observer.getId(), x, y, output)) return true;

        // Align inside the current tile before taking a turn around a corner.
        output.set(graph.x(current), graph.y(current));
        return canTravel(size, x, y, output.x, output.y);
    }

    private void rebuildField(int goal, long revision) {
        destination = goal;
        fieldRevision = revision;
        Arrays.fill(distance, -1);
        Arrays.fill(next, -1);
        if (!graph.isOpen(goal)) return;
        int tail = 0;
        queue[tail++] = goal;
        distance[goal] = 0;
        for (int head = 0; head < tail; head++) {
            int current = queue[head];
            for (int i = 0; i < graph.neighborCount(current); i++) {
                int neighbor = graph.neighbor(current, i);
                if (distance[neighbor] >= 0) continue;
                distance[neighbor] = distance[current] + 1;
                next[neighbor] = current;
                queue[tail++] = neighbor;
            }
        }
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
            float distance = pursuit.arrivalTarget.dst(x, y);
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

    public boolean isFreePosition(Rectangle body) {
        return TerrainQueries.isAreaClear(clearance, body.x, body.y, body.width, body.height);
    }

    /** Finds a graph point the body fits, optionally requiring travel through the original faces. */
    public boolean findRecoveryPoint(Rectangle body, boolean requireTravel, Vector2 output) {
        graph.refresh();
        BodySize size = new BodySize(body.width, body.height);
        float fromX = body.x + body.width / 2, fromY = body.y + body.height / 2;
        float best = Float.POSITIVE_INFINITY;
        for (int node = 0; node < graph.size(); node++) {
            if (!graph.isOpen(node)) continue;
            float x = graph.x(node), y = graph.y(node);
            float dx = x - fromX, dy = y - fromY;
            float distance = dx * dx + dy * dy;
            if (distance >= best || !canOccupy(size, x, y)) continue;
            if (requireTravel && !TerrainQueries.canTravel(physicalClearance, body.x, body.y, body.width, body.height, dx, dy)) continue;
            best = distance;
            output.set(x, y);
        }
        return best < Float.POSITIVE_INFINITY;
    }

    public void visitGraph(GraphVisitor visitor) {
        graph.refresh();
        for (int node = 0; node < graph.size(); node++) {
            if (!graph.isOpen(node)) continue;
            float x = graph.x(node), y = graph.y(node);
            for (int i = 0; i < graph.neighborCount(node); i++) {
                int neighbor = graph.neighbor(node, i);
                if (neighbor > node) visitor.edge(x, y, graph.x(neighbor), graph.y(neighbor));
            }
        }
        for (int node = 0; node < graph.size(); node++) {
            if (graph.isOpen(node)) visitor.node(graph.x(node), graph.y(node));
        }
    }

    private boolean canOccupy(BodySize size, float x, float y) {
        return TerrainQueries.isAreaClear(clearance, x - size.width / 2, y - size.height / 2, size.width, size.height);
    }

    private boolean canTravel(BodySize size, float x, float y, float toX, float toY) {
        return canOccupy(size, toX, toY) && TerrainQueries.canTravel(clearance, x - size.width / 2, y - size.height / 2,
                size.width, size.height, toX - x, toY - y);
    }

    private boolean pointToward(int node, BodySize size, long actorId, float fromX, float fromY, Vector2 output) {
        long seed = mix(actorId ^ (0x9E3779B97F4A7C15L * (node + 1L)));
        float marginX = Math.max(0, (graph.tileSize() - size.width) / 2 - COLLISION_EPSILON);
        float marginY = Math.max(0, (graph.tileSize() - size.height) / 2 - COLLISION_EPSILON);
        float x = graph.x(node), y = graph.y(node);
        output.set(x + (2 * unit(seed) - 1) * marginX * FLY_TILE_POINT_SPREAD,
                y + (2 * unit(mix(seed)) - 1) * marginY * FLY_TILE_POINT_SPREAD);
        if (canTravel(size, fromX, fromY, output.x, output.y)) return true;
        output.set(x, y);
        return canTravel(size, fromX, fromY, x, y);
    }
}
