package com.aramirezochoa.nyamnyam.screen.game.run.runtime.bubble;

import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Actor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.ActorComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.ActorWorld;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RoomSimulationContext;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Transform;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Array;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.BUBBLE_ATTRACTION_SPEED;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.BUBBLE_IMPULSE_DAMPING_PER_SECOND;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.BUBBLE_MAX_PUSH_SPEED;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.BUBBLE_SUSTAINED_PUSH_SPEED;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.BUBBLE_SUSTAINED_PUSH_METERS;

/** Steers the bubble and tracks the movement caused by lateral pushes. */
public final class BubbleMotor implements ActorComponent {
    private final ActorWorld world;
    private final Vector2 impulse = new Vector2();
    private float pendingPush;
    private float appliedPush;
    private float pushStepSeconds;
    private float fastPushDistance;

    BubbleMotor(ActorWorld world) { this.world = world; }

    public Vector2 getImpulse() { return impulse; }

    /** Presentation of pressure uses the existing lateral push state. */
    public boolean isBeingPushed() { return pendingPush != 0 || appliedPush != 0; }

    /** Queues the next horizontal push and reports whether the current push burst the bubble. */
    boolean push(Actor actor, float speed) {
        pendingPush = MathUtils.clamp(speed, -BUBBLE_MAX_PUSH_SPEED, BUBBLE_MAX_PUSH_SPEED);
        if (appliedPush * pendingPush <= 0) {
            fastPushDistance = 0;
            return false;
        }
        // Physics zeros horizontal velocity when terrain stops the bubble.
        if (actor.getMotion().velocity.x == 0) return true;
        float moved = (actor.getCollision().bounds.x - actor.getPreviousCollisionBounds().x)
                * Math.signum(appliedPush);
        if (moved <= BUBBLE_SUSTAINED_PUSH_SPEED * pushStepSeconds) {
            fastPushDistance = 0;
            return false;
        }
        fastPushDistance += moved;
        return fastPushDistance >= BUBBLE_SUSTAINED_PUSH_METERS;
    }

    @Override public void update(float deltaTime, Actor actor) {
        if (!actor.getLifecycle().isActive() || !actor.getCollision().active) return;

        Transform body = actor.getTransform();
        float x = body.position.x + body.size.x / 2;
        float y = body.position.y + body.size.y / 2;
        float nearestDistance2 = Float.POSITIVE_INFINITY;
        Vector2 velocity = actor.getMotion().velocity.setZero();
        Array<Actor> actors = world.getActors();
        int focusIndex = 0;
        for (int i = 0; i < actors.size; i++) {
            Actor candidate = actors.get(i);
            if (candidate.getComponent(BubbleFocus.class) == null) continue;
            long seed = mix(actor.getId() ^ (0x9E3779B97F4A7C15L * ++focusIndex));
            if (!candidate.getLifecycle().isActive()) continue;
            Transform focus = candidate.getTransform();
            float dx = focus.position.x + unit(seed) * focus.size.x - x;
            float dy = focus.position.y + unit(mix(seed)) * focus.size.y - y;
            float distance2 = dx * dx + dy * dy;
            if (distance2 < nearestDistance2) {
                nearestDistance2 = distance2;
                velocity.set(dx, dy);
            }
        }

        velocity.nor().scl(BUBBLE_ATTRACTION_SPEED).add(impulse).limit(BUBBLE_MAX_PUSH_SPEED);
        appliedPush = pendingPush;
        pendingPush = 0;
        pushStepSeconds = deltaTime;
        if (appliedPush == 0) {
            fastPushDistance = 0;
        } else {
            // While pushed, horizontal movement comes from the contact. Vertical drift continues.
            velocity.x = appliedPush;
        }
        impulse.scl(Math.max(0, 1 - BUBBLE_IMPULSE_DAMPING_PER_SECOND * deltaTime));
    }

    private static long mix(long value) {
        value = (value ^ (value >>> 30)) * 0xBF58476D1CE4E5B9L;
        value = (value ^ (value >>> 27)) * 0x94D049BB133111EBL;
        return value ^ (value >>> 31);
    }

    private static float unit(long value) {
        return (value >>> 40) / (float) (1L << 24);
    }
}
