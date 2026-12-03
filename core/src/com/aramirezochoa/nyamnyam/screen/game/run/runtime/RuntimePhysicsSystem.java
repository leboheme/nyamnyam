package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.aramirezochoa.nyamnyam.screen.game.core.CollisionWorld;
import com.aramirezochoa.nyamnyam.screen.game.core.TileType;
import com.badlogic.gdx.math.Rectangle;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.ROOM_FREE_ENTITY_GRAVITY;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.ROOM_PHYSICS_MAX_MOVEMENT_STEP;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.ROOM_TERMINAL_FALL_SPEED;

/** Integrates runtime actors against room terrain independently of their behavior or role. */
public final class RuntimePhysicsSystem {
    private static final float EPSILON = 0.01f;
    private final CollisionWorld collisionWorld;

    public RuntimePhysicsSystem(CollisionWorld collisionWorld) {
        this.collisionWorld = collisionWorld;
    }

    public void update(RuntimeWorld world, float deltaTime) {
        if (deltaTime <= 0) return;
        for (RuntimeActor actor : world.getActors()) {
            if (!actor.getLifecycle().isActive() || !actor.getCollision().active) continue;
            RuntimeMotion motion = actor.getMotion();
            if (motion.affectedByGravity) {
                motion.velocity.y = Math.max(-ROOM_TERMINAL_FALL_SPEED,
                        motion.velocity.y - ROOM_FREE_ENTITY_GRAVITY * deltaTime);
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
        }
    }

    private void moveHorizontal(RuntimeActor actor, float dx) {
        if (dx == 0) return;
        Rectangle bounds = actor.getCollision().bounds;
        float allowed = movementFraction(bounds, dx, 0);
        move(actor, dx * allowed, 0);
        if (allowed < 1) actor.getMotion().velocity.x = 0;
    }

    private void moveVertical(RuntimeActor actor, float dy) {
        if (dy == 0) return;
        Rectangle bounds = actor.getCollision().bounds;
        if (dy < 0) {
            float floor = findCrossedFloor(bounds, dy);
            if (!Float.isNaN(floor)) {
                move(actor, 0, floor - bounds.y);
                actor.getMotion().velocity.y = 0;
                actor.getMotion().grounded = true;
                return;
            }
        }
        float allowed = movementFraction(bounds, 0, dy);
        move(actor, 0, dy * allowed);
        if (allowed < 1) {
            if (dy < 0) actor.getMotion().grounded = true;
            actor.getMotion().velocity.y = 0;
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

    private float movementFraction(Rectangle bounds, float dx, float dy) {
        if (canOccupy(bounds, dx, dy)) return 1;
        float allowed = 0;
        float blocked = 1;
        for (int i = 0; i < 16; i++) {
            float middle = (allowed + blocked) / 2;
            if (canOccupy(bounds, dx * middle, dy * middle)) allowed = middle;
            else blocked = middle;
        }
        return allowed;
    }

    private boolean canOccupy(Rectangle bounds, float dx, float dy) {
        float x = bounds.x + dx;
        float y = bounds.y + dy;
        if (x < collisionWorld.getTileSize() || y < collisionWorld.getTileSize()
                || x + bounds.width > collisionWorld.getWidth() - collisionWorld.getTileSize()
                || y + bounds.height > collisionWorld.getHeight() - collisionWorld.getTileSize()) return false;
        int tile = collisionWorld.getTileSize();
        int firstColumn = (int) Math.floor((x + 0.01f) / tile);
        int lastColumn = (int) Math.floor((x + bounds.width - 0.01f) / tile);
        int firstRow = (int) Math.floor((y + 0.01f) / tile);
        int lastRow = (int) Math.floor((y + bounds.height - 0.01f) / tile);
        for (int row = firstRow; row <= lastRow; row++) {
            for (int column = firstColumn; column <= lastColumn; column++) {
                if (collisionWorld.hasTile(column, row)
                        && collisionWorld.getTileType(column, row) == TileType.SOLID) return false;
            }
        }
        return collisionWorld.containsBounds(x, y, bounds.width, bounds.height);
    }
}
