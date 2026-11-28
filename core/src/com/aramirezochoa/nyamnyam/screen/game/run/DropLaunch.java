package com.aramirezochoa.nyamnyam.screen.game.run;

import com.aramirezochoa.nyamnyam.screen.game.core.CollisionWorld;
import com.aramirezochoa.nyamnyam.screen.game.core.CollisionBody;
import com.aramirezochoa.nyamnyam.screen.game.core.CollisionLayer;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.meal.MealType;
import com.aramirezochoa.nyamnyam.screen.game.gui.ToothShape;
import com.aramirezochoa.nyamnyam.screen.game.core.BodyMotion;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.*;

/** Visual reward in transit. Contains spawn data, implements the shared portal body contract while in flight. */
final class DropLaunch implements CollisionBody {
    final MealType mealType;
    final PickupType pickupType;
    private final TextureRegion image;
    final float size;
    float x, y;
    private final Vector2 velocity = new Vector2();
    private final Rectangle bounds = new Rectangle();
    private float rotation;
    private final BodyMotion motion = new BodyMotion();
    @Override public BodyMotion getMotion() { return motion; }

    DropLaunch(MealType mealType, PickupType pickupType, TextureRegion image,
               float size, float x, float y, float vx, float vy) {
        this.mealType = mealType;
        this.pickupType = pickupType;
        this.image = image;
        this.size = size;
        this.x = x;
        this.y = y;
        velocity.set(vx, vy);
    }

    RoomState.Launch snapshot() {
        return new RoomState.Launch(mealType, pickupType, size, x, y, velocity.x, velocity.y, rotation, motion.getInertiaX(), motion.getInertiaY());
    }

    void setRotation(float rotation) {
        this.rotation = rotation;
    }

    boolean update(float delta, CollisionWorld world, RoomPortalService portals) {
        if (portals.isExiting(this)) return false;
        motion.beginStep(delta);
        velocity.y -= ROOM_FREE_ENTITY_GRAVITY * delta;
        motion.limitVertical(velocity, -ROOM_TERMINAL_FALL_SPEED, Float.MAX_VALUE);
        int steps = Math.max(1, (int)Math.ceil(Math.max(Math.abs(velocity.x), Math.abs(velocity.y))
                * delta / ROOM_PHYSICS_MAX_MOVEMENT_STEP));
        float dt = delta / steps;
        int tile = world.getTileSize();
        for (int i = 0; i < steps; i++) {
            if (portals.tryMove(this, velocity.x * dt, velocity.y * dt)) continue;
            float dx = velocity.x * dt;
            float horizontal = RoomContainment.movementFraction(world, x, y, size, size, dx, 0);
            float nx = x + dx * horizontal;
            if (horizontal < 1) {
                velocity.x = -velocity.x * DROP_ROOM_RESTITUTION;
                motion.contactTiles(true, false);
            }
            float dy = velocity.y * dt;
            float vertical = RoomContainment.movementFraction(world, nx, y, size, size, 0, dy);
            float ny = y + dy * vertical;
            if (dy > 0 && vertical < 1) {
                velocity.y = -Math.abs(velocity.y) * DROP_ROOM_RESTITUTION;
                motion.contactTiles(false, true);
            }
            if (dy < 0) {
                float floor = vertical < 1 ? ny : Float.NEGATIVE_INFINITY;
                for (int row = Math.max(0, (int)Math.floor(ny / tile) - 1);
                     row <= (int)Math.floor(y / tile); row++) {
                    float top = (row + 1) * tile;
                    if (top > y + 0.001f || top < ny) continue;
                    for (int col = (int)Math.floor((nx + 0.001f) / tile);
                         col <= (int)Math.floor((nx + size - 0.001f) / tile); col++) {
                        if (world.hasTile(col, row)) floor = Math.max(floor, top);
                    }
                }
                if (floor != Float.NEGATIVE_INFINITY) {
                    x = nx;
                    y = floor;
                    velocity.y = 0;
                    motion.contactTiles(false, true);
                    motion.finishStep(velocity);
                    return true;
                }
            }
            x = nx;
            y = ny;
        }
        if (!portals.isExiting(this)) motion.finishStep(velocity);
        rotation -= Math.signum(velocity.x) * DROP_SPIN_DEGREES_PER_SECOND * delta;
        return false;
    }

    @Override public CollisionLayer getCollisionLayer() {
        return CollisionLayer.FREE;
    }
    @Override public Rectangle getCollisionBounds() { return bounds.set(x, y, size, size); }
    @Override public Vector2 getCollisionVelocity() { return velocity; }
    @Override public float getCollisionRotation() { return rotation; }
    @Override public void setCollisionRotation(float degrees) { rotation = degrees; }
    @Override public boolean isCollisionActive() { return true; }
    @Override public void moveByCollision(float dx, float dy) { x += dx; y += dy; }

    void render(Batch batch) {
        if (image != null) batch.draw(image, x, y, size / 2, size / 2, size, size, 1, 1, rotation);
    }

    void render(ShapeRenderer shapes) {
        if (pickupType == null) return;
        ToothShape.draw(shapes, x, y, size, pickupType.halves, pickupType.caries, rotation);
    }
}
