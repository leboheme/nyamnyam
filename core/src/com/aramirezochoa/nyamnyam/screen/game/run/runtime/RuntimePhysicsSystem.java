package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.aramirezochoa.nyamnyam.screen.game.core.RoomCollisionWorld;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomInstance;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomMaterial;
import com.badlogic.gdx.math.Intersector;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.IdentityMap;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.ROOM_RUNTIME_GRAVITY;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.ROOM_PHYSICS_MAX_MOVEMENT_STEP;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.ROOM_TERMINAL_FALL_SPEED;

/** Integrates runtime actors against room terrain independently of their behavior or role. */
public final class RuntimePhysicsSystem {
    private static final float EPSILON = 0.01f;
    private final RoomCollisionWorld collisionWorld;
    private final RuntimeContainment containment;
    private final RuntimePortalSystem portals;
    private final RuntimeWorld world;
    private final Rectangle tileBounds = new Rectangle();
    private final Rectangle nextBounds = new Rectangle();
    private final Rectangle contactBounds = new Rectangle();
    private final IdentityMap<RuntimeActor, RuntimeActor> reboundSupports = new IdentityMap<>();

    public RuntimePhysicsSystem(RoomCollisionWorld collisionWorld, RuntimeContainment containment,
                                RuntimeWorld world) {
        this.collisionWorld = collisionWorld;
        this.containment = containment;
        this.world = world;
        portals = new RuntimePortalSystem(this);
    }

    public RuntimePortalSystem getPortals() { return portals; }

    RoomInstance room() { return collisionWorld.getRoom(); }

    public void update(float deltaTime) {
        if (deltaTime <= 0) return;
        for (RuntimeActor actor : world.getActors()) {
            if (!actor.getLifecycle().isActive() || !actor.getCollision().active) continue;
            actor.capturePreviousCollisionBounds();
            RuntimeMotion motion = actor.getMotion();
            motion.beginStep();
            if (motion.affectedByGravity) {
                motion.accelerateVertical(-ROOM_RUNTIME_GRAVITY * deltaTime);
                motion.velocity.y = Math.max(-ROOM_TERMINAL_FALL_SPEED + motion.inertia.y,
                        motion.velocity.y);
            }
            motion.velocity.mulAdd(motion.acceleration, deltaTime);
            motion.grounded = false;
            int steps = Math.max(1, (int) Math.ceil(Math.max(Math.abs(motion.velocity.x),
                    Math.abs(motion.velocity.y))
                    * deltaTime / ROOM_PHYSICS_MAX_MOVEMENT_STEP));
            float stepTime = deltaTime / steps;
            actor.syncCollisionBounds();
            for (int i = 0; i < steps; i++) {
                moveHorizontal(actor, motion.velocity.x * stepTime);
                moveVertical(actor, motion.velocity.y * stepTime);
            }
            motion.finishStep(deltaTime);
        }
        resolveActorContacts(world.getActors());
    }

    private void resolveActorContacts(Array<RuntimeActor> actors) {
        for (int i = 0; i < actors.size; i++) {
            RuntimeActor actor = actors.get(i);
            if (canContact(actor)) resolveRebound(actor, actors);
        }
        for (int i = 0; i < actors.size; i++) {
            RuntimeActor first = actors.get(i);
            if (!canContact(first)) continue;
            RuntimeContactHandler firstHandler = first.getComponent(RuntimeContactHandler.class);
            for (int j = i + 1; j < actors.size && canContact(first); j++) {
                RuntimeActor second = actors.get(j);
                if (!canContact(second)) continue;
                RuntimeContactHandler secondHandler = second.getComponent(RuntimeContactHandler.class);
                if (firstHandler == null && secondHandler == null) continue;
                boolean firstRebounded = second == reboundSupports.get(first);
                boolean secondRebounded = first == reboundSupports.get(second);
                if (!firstRebounded && !secondRebounded && !touchDuringStep(first, second)) continue;
                if (firstHandler != null) firstHandler.onContact(first, second, secondRebounded);
                if (secondHandler != null) secondHandler.onContact(second, first, firstRebounded);
            }
        }
        reboundSupports.clear();
    }

    private void resolveRebound(RuntimeActor actor, Array<RuntimeActor> actors) {
        RuntimeIntentComponent input = actor.getIntentComponent();
        if (input == null || !input.getIntent().jump || actor.getMotion().velocity.y > 0) return;
        RuntimeRebound rebound = actor.getComponent(RuntimeRebound.class);
        if (rebound == null || !rebound.canRebound(actor)) return;

        Rectangle before = actor.getPreviousCollisionBounds();
        Rectangle now = actor.getCollision().bounds;
        float firstCrossing = Float.POSITIVE_INFINITY;
        float supportTop = 0;
        RuntimeActor support = null;
        int tile = collisionWorld.getTileSize();
        RoomInstance room = room();
        int firstCol = Math.max(1, (int) Math.floor(Math.min(before.x, now.x) / tile));
        int lastCol = Math.min(room.getWidth(), (int) Math.floor(
                Math.max(before.x + before.width, now.x + now.width) / tile));
        int firstRow = Math.max(1, (int) Math.floor(now.y / tile) - 1);
        int lastRow = Math.min(room.getHeight(), (int) Math.floor(before.y / tile));
        for (int row = firstRow; row <= lastRow; row++) {
            for (int col = firstCol; col <= lastCol; col++) {
                if (materialAt(col, row) != RoomMaterial.REBOUND) continue;
                tileBounds.set(col * tile, row * tile, tile, tile);
                float crossing = topCrossing(before, now, tileBounds, tileBounds);
                float top = tileBounds.y + tileBounds.height;
                if (crossing < firstCrossing && canOccupy(actor, now, 0, top - now.y)) {
                    firstCrossing = crossing;
                    supportTop = top;
                }
            }
        }
        for (int i = 0; i < actors.size; i++) {
            RuntimeActor candidate = actors.get(i);
            if (candidate == actor || candidate.getCollision().material != RoomMaterial.REBOUND
                    || !canContact(candidate)) continue;
            Rectangle bounds = candidate.getCollision().bounds;
            float crossing = topCrossing(before, now, candidate.getPreviousCollisionBounds(), bounds);
            float top = bounds.y + bounds.height;
            if ((crossing < firstCrossing || (crossing == firstCrossing
                    && crossing != Float.POSITIVE_INFINITY && top > supportTop))
                    && canOccupy(actor, now, 0, top - now.y)) {
                support = candidate;
                firstCrossing = crossing;
                supportTop = top;
            }
        }
        if (firstCrossing == Float.POSITIVE_INFINITY) return;
        move(actor, 0, supportTop - now.y);
        rebound.rebound(actor);
        if (support != null) reboundSupports.put(actor, support);
    }

    private float topCrossing(Rectangle before, Rectangle now,
                              Rectangle supportBefore, Rectangle supportNow) {
        float oldGap = before.y - (supportBefore.y + supportBefore.height);
        float newGap = now.y - (supportNow.y + supportNow.height);
        if (oldGap < -EPSILON || newGap > EPSILON || newGap >= oldGap)
            return Float.POSITIVE_INFINITY;

        float time = Math.max(0, Math.min(1, oldGap / (oldGap - newGap)));
        float x = before.x + (now.x - before.x) * time;
        float supportX = supportBefore.x + (supportNow.x - supportBefore.x) * time;
        return x < supportX + supportNow.width && x + now.width > supportX
                ? time : Float.POSITIVE_INFINITY;
    }

    private boolean canContact(RuntimeActor actor) {
        return actor.getLifecycle().isActive() && actor.getCollision().active
                && !portals.isInTransit(actor);
    }

    private boolean touchDuringStep(RuntimeActor first, RuntimeActor second) {
        Rectangle firstNow = first.getCollision().bounds;
        Rectangle firstBefore = first.getPreviousCollisionBounds();
        Rectangle secondNow = second.getCollision().bounds;
        Rectangle secondBefore = second.getPreviousCollisionBounds();
        // Sweep the first box's origin in the second box's frame of reference.
        contactBounds.set(-firstNow.width, -firstNow.height,
                firstNow.width + secondNow.width, firstNow.height + secondNow.height);
        return Intersector.intersectSegmentRectangle(firstBefore.x - secondBefore.x,
                firstBefore.y - secondBefore.y, firstNow.x - secondNow.x,
                firstNow.y - secondNow.y, contactBounds);
    }

    private void moveHorizontal(RuntimeActor actor, float dx) {
        if (dx == 0) return;
        if (portals.tryMove(actor, dx, 0)) return;
        Rectangle bounds = actor.getCollision().bounds;
        float allowed = movementFraction(actor, bounds, dx, 0);
        move(actor, dx * allowed, 0);
        if (allowed < 1) {
            actor.getMotion().velocity.x = 0;
            actor.getMotion().contactTiles(true, false);
        }
    }

    private void moveVertical(RuntimeActor actor, float dy) {
        if (dy == 0) return;
        if (portals.tryMove(actor, 0, dy)) return;
        Rectangle bounds = actor.getCollision().bounds;
        if (dy < 0) {
            float floor = findCrossedFloor(actor, bounds, dy);
            if (!Float.isNaN(floor)) {
                move(actor, 0, floor - bounds.y);
                actor.getMotion().velocity.y = 0;
                actor.getMotion().contactTiles(false, true);
                actor.getMotion().grounded = true;
                return;
            }
        }
        float allowed = movementFraction(actor, bounds, 0, dy);
        move(actor, 0, dy * allowed);
        if (allowed < 1) {
            if (dy < 0) actor.getMotion().grounded = true;
            actor.getMotion().velocity.y = 0;
            actor.getMotion().contactTiles(false, true);
        }
    }

    private void move(RuntimeActor actor, float dx, float dy) {
        actor.getTransform().position.add(dx, dy);
        actor.syncCollisionBounds();
    }

    /** A supporting top is hit only when crossed downwards from above. */
    private float findCrossedFloor(RuntimeActor actor, Rectangle bounds, float dy) {
        int tile = collisionWorld.getTileSize();
        float nextBottom = bounds.y + dy;
        int firstColumn = (int) Math.floor((bounds.x + 0.01f) / tile);
        int lastColumn = (int) Math.floor((bounds.x + bounds.width - 0.01f) / tile);
        int firstRow = Math.max(0, (int) Math.floor(nextBottom / tile) - 1);
        int lastRow = (int) Math.floor(bounds.y / tile);
        float floor = nextBottom < tile ? tile : Float.NaN;
        nextBounds.set(bounds.x, nextBottom, bounds.width, bounds.height);
        for (int row = firstRow; row <= lastRow; row++) {
            float top = (row + 1) * tile;
            if (!Float.isNaN(floor) && top <= floor) continue;
            for (int column = firstColumn; column <= lastColumn; column++) {
                if (!materialAt(column, row).supportsTop()) continue;
                tileBounds.set(column * tile, row * tile, tile, tile);
                if (topCrossing(bounds, nextBounds, tileBounds, tileBounds) < Float.POSITIVE_INFINITY) {
                    floor = top;
                    break;
                }
            }
        }
        Array<RuntimeActor> actors = world.getActors();
        for (int i = 0; i < actors.size; i++) {
            RuntimeActor candidate = actors.get(i);
            if (candidate == actor || !candidate.getCollision().material.supportsTop()
                    || !canContact(candidate)) continue;
            Rectangle support = candidate.getCollision().bounds;
            float top = support.y + support.height;
            if ((Float.isNaN(floor) || top > floor)
                    && topCrossing(bounds, nextBounds, support, support) < Float.POSITIVE_INFINITY) {
                floor = top;
            }
        }
        return floor;
    }

    private RoomMaterial materialAt(int column, int row) {
        RoomInstance room = room();
        if (column < 1 || column > room.getWidth() || row < 1 || row > room.getHeight())
            return RoomMaterial.DEFAULT;
        RoomMaterial material = room.getMaterialAt(column - 1, room.getHeight() - row);
        return material == null ? RoomMaterial.DEFAULT : material;
    }

    private float movementFraction(RuntimeActor actor, Rectangle bounds, float dx, float dy) {
        if (canOccupy(actor, bounds, dx, dy)) return 1;
        float allowed = 0;
        float blocked = 1;
        for (int i = 0; i < 16; i++) {
            float middle = (allowed + blocked) / 2;
            if (canOccupy(actor, bounds, dx * middle, dy * middle)) allowed = middle;
            else blocked = middle;
        }
        return allowed;
    }

    private boolean canOccupy(RuntimeActor actor, Rectangle bounds, float dx, float dy) {
        return canOccupy(actor, bounds.x + dx, bounds.y + dy, bounds.width, bounds.height);
    }

    boolean canOccupy(RuntimeActor actor, float x, float y, float width, float height) {
        if (!containment.contains(actor, x, y, width, height)) return false;
        int tile = collisionWorld.getTileSize();
        int firstColumn = (int) Math.floor((x + 0.01f) / tile);
        int lastColumn = (int) Math.floor((x + width - 0.01f) / tile);
        int firstRow = (int) Math.floor((y + 0.01f) / tile);
        int lastRow = (int) Math.floor((y + height - 0.01f) / tile);
        for (int row = firstRow; row <= lastRow; row++) {
            for (int column = firstColumn; column <= lastColumn; column++) {
                if (materialAt(column, row).blocksOccupancy()) return false;
            }
        }
        Array<RuntimeActor> actors = world.getActors();
        for (int i = 0; i < actors.size; i++) {
            RuntimeActor candidate = actors.get(i);
            if (candidate == actor || !candidate.getCollision().material.blocksOccupancy()
                    || !canContact(candidate)) continue;
            Rectangle bounds = candidate.getCollision().bounds;
            if (x + EPSILON < bounds.x + bounds.width && x + width - EPSILON > bounds.x
                    && y + EPSILON < bounds.y + bounds.height && y + height - EPSILON > bounds.y)
                return false;
        }
        return true;
    }
}
