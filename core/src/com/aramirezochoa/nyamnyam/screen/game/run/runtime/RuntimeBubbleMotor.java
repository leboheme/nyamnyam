package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Array;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.BUBBLE_ATTRACTION_SPEED;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.BUBBLE_IMPULSE_DAMPING_PER_SECOND;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.BUBBLE_MAX_PUSH_SPEED;

/** Chooses a stable attraction target and combines it with the bubble's initial impulse. */
final class RuntimeBubbleMotor implements RuntimeComponent {
    private final RuntimeWorld world;
    private final Vector2 impulse = new Vector2();

    RuntimeBubbleMotor(RuntimeWorld world) { this.world = world; }

    Vector2 getImpulse() { return impulse; }

    @Override public void update(float deltaTime, RuntimeActor actor) {
        if (!actor.getLifecycle().isActive() || !actor.getCollision().active) return;

        RuntimeTransform body = actor.getTransform();
        float x = body.position.x + body.size.x / 2;
        float y = body.position.y + body.size.y / 2;
        float nearestDistance2 = Float.POSITIVE_INFINITY;
        Vector2 velocity = actor.getMotion().velocity.setZero();
        Array<RuntimeActor> actors = world.getActors();
        int focusIndex = 0;
        for (int i = 0; i < actors.size; i++) {
            RuntimeActor candidate = actors.get(i);
            if (candidate.getComponent(RuntimeBubbleFocus.class) == null) continue;
            long seed = mix(actor.getId() ^ (0x9E3779B97F4A7C15L * ++focusIndex));
            if (!candidate.getLifecycle().isActive()) continue;
            RuntimeTransform focus = candidate.getTransform();
            float dx = focus.position.x + unit(seed) * focus.size.x - x;
            float dy = focus.position.y + unit(mix(seed)) * focus.size.y - y;
            float distance2 = dx * dx + dy * dy;
            if (distance2 < nearestDistance2) {
                nearestDistance2 = distance2;
                velocity.set(dx, dy);
            }
        }

        velocity.nor().scl(BUBBLE_ATTRACTION_SPEED).add(impulse).limit(BUBBLE_MAX_PUSH_SPEED);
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
