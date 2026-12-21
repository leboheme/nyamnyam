package com.aramirezochoa.nyamnyam.screen.game.run.runtime.drop;

import com.aramirezochoa.nyamnyam.media.MediaManager;
import com.aramirezochoa.nyamnyam.screen.game.room.CollisionWorld;
import com.aramirezochoa.nyamnyam.screen.game.run.PickupType;
import com.aramirezochoa.nyamnyam.screen.game.run.RoomContainment;
import com.aramirezochoa.nyamnyam.screen.game.run.RunState;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Actor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.ContactHandler;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Transform;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.player.PlayerComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.player.PlayerRenderer;
import com.badlogic.gdx.math.Vector2;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.*;

/** Runs the initial reward flight and handles pickup contacts once landed. */
public final class DropComponent implements ContactHandler {
    private static final float EPSILON = 0.00003125f;

    private final String foodId;
    private final PickupType pickup;
    private final CollisionWorld terrain;
    private final RunState runState;
    private final MediaManager media;
    private boolean landed;

    DropComponent(String foodId, PickupType pickup, boolean landed, CollisionWorld terrain,
                         RunState runState, MediaManager media) {
        this.foodId = foodId;
        this.pickup = pickup;
        this.landed = landed;
        this.terrain = terrain;
        this.runState = runState;
        this.media = media;
    }

    public String getFoodId() { return foodId; }
    public PickupType getPickup() { return pickup; }
    public boolean isLanded() { return landed; }

    @Override public void update(float deltaTime, Actor actor) {
        if (landed || deltaTime <= 0) return;
        Transform body = actor.getTransform();
        Vector2 velocity = actor.getMotion().velocity;
        velocity.y = Math.max(-ROOM_TERMINAL_FALL_SPEED, velocity.y - ROOM_FREE_ENTITY_GRAVITY * deltaTime);
        int steps = Math.max(1, (int) Math.ceil(Math.max(Math.abs(velocity.x), Math.abs(velocity.y))
                * deltaTime / ROOM_PHYSICS_MAX_MOVEMENT_STEP));
        float dt = deltaTime / steps;
        float width = body.size.x, height = body.size.y;
        for (int i = 0; i < steps; i++) {
            float x = body.position.x, y = body.position.y;
            float dx = velocity.x * dt;
            float horizontal = RoomContainment.movementFraction(terrain, x, y, width, height, dx, 0);
            x += dx * horizontal;
            if (horizontal < 1) velocity.x *= -DROP_ROOM_RESTITUTION;

            float dy = velocity.y * dt;
            float vertical = RoomContainment.movementFraction(terrain, x, y, width, height, 0, dy);
            float nextY = y + dy * vertical;
            if (dy < 0) {
                float floor = crossedFloor(x, width, y, nextY, vertical < 1);
                if (floor != Float.NEGATIVE_INFINITY) {
                    body.position.set(x, floor);
                    body.rotation = 0;
                    actor.syncCollisionBounds();
                    actor.getMotion().clear();
                    actor.getMotion().affectedByGravity = true;
                    actor.getCollision().active = true;
                    actor.getCollision().displaceable = true;
                    landed = true;
                    return;
                }
            } else if (dy > 0 && vertical < 1) {
                velocity.y *= -DROP_ROOM_RESTITUTION;
            }
            body.position.set(x, nextY);
        }
        body.rotation -= Math.signum(velocity.x) * DROP_SPIN_DEGREES_PER_SECOND * deltaTime;
        actor.syncCollisionBounds();
    }

    private float crossedFloor(float x, float width, float y, float nextY, boolean atBoundary) {
        float tile = terrain.getTileSize();
        float floor = atBoundary ? nextY : Float.NEGATIVE_INFINITY;
        for (int row = Math.max(0, (int) Math.floor(nextY / tile) - 1);
             row <= (int) Math.floor(y / tile); row++) {
            float top = (row + 1) * tile;
            if (top > y + EPSILON || top < nextY || top <= floor) continue;
            for (int col = (int) Math.floor((x + EPSILON) / tile);
                 col <= (int) Math.floor((x + width - EPSILON) / tile); col++) {
                if (terrain.hasTile(col, row) && terrain.getTileType(col, row).supportsTop()) {
                    floor = top;
                    break;
                }
            }
        }
        return floor;
    }

    @Override public void onContact(Actor actor, Actor other, boolean otherRebounded) {
        PlayerComponent player = other.getComponent(PlayerComponent.class);
        if (!landed || !actor.getLifecycle().isActive() || player == null
                || player.isDefeated() || runState.getToothHealth().isDefeated()) return;
        if (pickup != null && !applyPickup()) return;
        actor.getLifecycle().requestRemoval();
        PlayerRenderer renderer = other.getComponent(PlayerRenderer.class);
        if (pickup == null && renderer != null) renderer.showEating();
        media.playSound(MediaManager.SOUND_NYAM_MEAL);
    }

    private boolean applyPickup() {
        if (pickup == PickupType.SODA) return runState.collectSoda();
        return pickup.caries ? runState.getToothHealth().addCaries(pickup.halves)
                : runState.getToothHealth().restoreNormal(pickup.halves);
    }
}
