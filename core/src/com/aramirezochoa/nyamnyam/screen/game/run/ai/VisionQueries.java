package com.aramirezochoa.nyamnyam.screen.game.run.ai;

import com.aramirezochoa.nyamnyam.screen.game.room.CollisionWorld;
import com.aramirezochoa.nyamnyam.screen.game.room.TerrainQueries;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.DirectionType;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.VisionField;
import com.badlogic.gdx.math.Rectangle;

/** Geometry of visibility from an observer's eye to a target body. */
final class VisionQueries {
    private VisionQueries() { }

    static boolean canSee(CollisionWorld world, float eyeX, float eyeY, DirectionType direction,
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
