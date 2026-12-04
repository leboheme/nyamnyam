package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.aramirezochoa.nyamnyam.screen.game.core.CollisionWorld;
import com.aramirezochoa.nyamnyam.screen.game.core.TileType;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomInstance;
import com.badlogic.gdx.math.Rectangle;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.ROOM_RUNTIME_GRAVITY;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.ROOM_PHYSICS_MAX_MOVEMENT_STEP;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.ROOM_TERMINAL_FALL_SPEED;

/** Integrates runtime actors against room terrain independently of their behavior or role. */
public final class RuntimePhysicsSystem {
    private static final float EPSILON = 0.01f;
    private final CollisionWorld collisionWorld;
    private final RuntimeContainment containment;
    private final RuntimePortalSystem portals;

    public RuntimePhysicsSystem(CollisionWorld collisionWorld, RuntimeContainment containment,
                                RoomInstance room) {
        this.collisionWorld = collisionWorld;
        this.containment = containment;
        portals = new RuntimePortalSystem(this, room);
    }

    public RuntimePortalSystem getPortals() { return portals; }

    public void update(RuntimeWorld world, float deltaTime) {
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
            float floor = findCrossedFloor(bounds, dy);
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
    private float findCrossedFloor(Rectangle bounds, float dy) {
        int tile = collisionWorld.getTileSize();
        float nextBottom = bounds.y + dy;
        int firstColumn = (int) Math.floor((bounds.x + 0.01f) / tile);
        int lastColumn = (int) Math.floor((bounds.x + bounds.width - 0.01f) / tile);
        int firstRow = Math.max(0, (int) Math.floor(nextBottom / tile) - 1);
        int lastRow = (int) Math.floor(bounds.y / tile);
        float floor = nextBottom < tile ? tile : Float.NaN;
        for (int row = firstRow; row <= lastRow; row++) {
            float top = (row + 1) * tile;
            if (top > bounds.y + EPSILON || top < nextBottom - EPSILON) continue;
            for (int column = firstColumn; column <= lastColumn; column++) {
                if (collisionWorld.hasTile(column, row)
                        && collisionWorld.getTileType(column, row).supportsTop()
                        && (Float.isNaN(floor) || top > floor)) floor = top;
            }
        }
        return floor;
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
                if (collisionWorld.hasTile(column, row)
                        && collisionWorld.getTileType(column, row) == TileType.SOLID) return false;
            }
        }
        return true;
    }
}
