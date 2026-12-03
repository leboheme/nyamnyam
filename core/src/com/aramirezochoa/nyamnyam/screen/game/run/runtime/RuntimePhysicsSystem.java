package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.aramirezochoa.nyamnyam.screen.game.core.CollisionWorld;
import com.aramirezochoa.nyamnyam.screen.game.core.TileType;
import com.badlogic.gdx.math.Rectangle;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.ROOM_FREE_ENTITY_GRAVITY;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.ROOM_PHYSICS_MAX_MOVEMENT_STEP;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.ROOM_TERMINAL_FALL_SPEED;

/** Basic JSON physics: gravity, substepped movement and solid-tile response. */
public final class RuntimePhysicsSystem {
    private final CollisionWorld collisionWorld;

    public RuntimePhysicsSystem(CollisionWorld collisionWorld) {
        this.collisionWorld = collisionWorld;
    }

    public void update(RuntimeWorld world, float deltaTime) {
        for (RuntimeActor actor : world.getActors()) {
            if (!actor.getLifecycle().isActive() || !actor.getCollision().active) continue;
            RuntimeMotion motion = actor.getMotion();
            if (!actor.getCollision().layer.isAffectedByGravity()) continue;
            motion.grounded = false;
            motion.velocity.y = Math.max(-ROOM_TERMINAL_FALL_SPEED,
                    motion.velocity.y - ROOM_FREE_ENTITY_GRAVITY * deltaTime);
            int steps = Math.max(1, (int) Math.ceil(Math.max(Math.abs(motion.velocity.x),
                    Math.abs(motion.velocity.y)) * deltaTime / ROOM_PHYSICS_MAX_MOVEMENT_STEP));
            float stepTime = deltaTime / steps;
            for (int i = 0; i < steps; i++) {
                moveHorizontal(actor, motion.velocity.x * stepTime);
                moveVertical(actor, motion.velocity.y * stepTime, motion);
            }
            actor.syncCollisionBounds();
        }
    }

    private void moveHorizontal(RuntimeActor actor, float dx) {
        if (dx == 0) return;
        Rectangle bounds = actor.getCollision().bounds;
        float allowed = movementFraction(bounds, dx, 0);
        actor.getTransform().position.x += dx * allowed;
        if (allowed < 1) actor.getMotion().velocity.x = 0;
    }

    private void moveVertical(RuntimeActor actor, float dy, RuntimeMotion motion) {
        if (dy == 0) return;
        Rectangle bounds = actor.getCollision().bounds;
        if (dy < 0) {
            float floor = findFloor(bounds, dy);
            if (!Float.isNaN(floor)) {
                actor.getTransform().position.y = floor;
                motion.velocity.y = 0;
                motion.grounded = true;
                return;
            }
        }
        float allowed = movementFraction(bounds, 0, dy);
        actor.getTransform().position.y += dy * allowed;
        if (allowed < 1) motion.velocity.y = 0;
    }

    private float findFloor(Rectangle bounds, float dy) {
        float nextBottom = bounds.y + dy;
        int tile = collisionWorld.getTileSize();
        int firstColumn = (int) Math.floor((bounds.x + 0.01f) / tile);
        int lastColumn = (int) Math.floor((bounds.x + bounds.width - 0.01f) / tile);
        int row = (int) Math.floor(nextBottom / tile);
        float floor = Float.NaN;
        for (int column = firstColumn; column <= lastColumn; column++) {
            if (collisionWorld.hasTile(column, row)
                    && collisionWorld.getTileType(column, row) != TileType.PLATFORM) {
                float top = (row + 1) * tile;
                if (Float.isNaN(floor) || top > floor) floor = top;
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
                        && collisionWorld.getTileType(column, row) != TileType.PLATFORM) return false;
            }
        }
        return collisionWorld.containsBounds(x, y, bounds.width, bounds.height);
    }
}
