package com.aramirezochoa.nyamnyam.screen.game.run.ai;

import com.aramirezochoa.nyamnyam.screen.game.run.actor.DirectionType;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.VisionField;

import com.aramirezochoa.nyamnyam.screen.game.room.CollisionWorld;
import com.aramirezochoa.nyamnyam.screen.game.room.TerrainQueries;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.Array;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeActor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeWorld;

/** Local visual observations; interpreting visible bodies belongs to the observer. */
public final class VisionQueries {
    private VisionQueries() { }

    /**
     * Finds active runtime actors visible from the observer's eye in the current area. The
     * result excludes the observer and replaces the contents of {@code output}; callers decide
     * which actors matter and must not treat this snapshot as lasting perception or memory.
     *
     * Reuse the same output array across observations. Each candidate can require several
     * terrain line checks, so schedule observations at a behavior-specific sensing interval
     * or when the situation changes instead of polling unconditionally every frame.
     */
    public static void observe(CollisionWorld terrain, RuntimeWorld world, RuntimeActor observer,
                               float eyeX, float eyeY, DirectionType direction, VisionField field,
                               Array<RuntimeActor> output) {
        output.clear();
        for (RuntimeActor candidate : world.getActors()) {
            if (candidate == observer || !candidate.getLifecycle().isActive()
                    || !candidate.getCollision().participatesInActorContacts()) continue;
            if (canSee(terrain, eyeX, eyeY, direction, field, candidate.getCollision().bounds)) {
                output.add(candidate);
            }
        }
    }

    public static boolean canSee(CollisionWorld world, float eyeX, float eyeY, DirectionType direction,
                                  VisionField field, Rectangle target) {
        float sign = direction == DirectionType.RIGHT ? 1 : -1;
        float near = direction == DirectionType.RIGHT ? target.x - eyeX : eyeX - target.x - target.width;
        float far = near + target.width;
        float bottom = target.y - eyeY, top = bottom + target.height;
        float extent = field.range * field.slope;
        // Separating axes of the triangle and rectangle, before any terrain lookup.
        if (far < 0 || near > field.range || bottom > extent || top < -extent
                || field.slope * far + top < 0 || field.slope * near + bottom > 2 * extent
                || field.slope * far - bottom < 0 || field.slope * near - top > 2 * extent) return false;
        float sampleX = target.x + target.width / 2;
        float forward = (sampleX - eyeX) * sign;
        if (forward < 0 || forward > field.range) return false;
        int visible = 0;
        for (int i = 0; i < VisionField.SAMPLE_COUNT; i++) {
            float sampleY = target.y + target.height * ((i + 0.5f) / VisionField.SAMPLE_COUNT);
            if (Math.abs(sampleY - eyeY) <= forward * field.slope
                    && TerrainQueries.hasLineOfSight(world, eyeX, eyeY, sampleX, sampleY)) {
                if (++visible >= field.requiredVisibleSamples) return true;
            }
            int remaining = VisionField.SAMPLE_COUNT - i - 1;
            if (visible + remaining < field.requiredVisibleSamples) return false;
        }
        return false;
    }
}
