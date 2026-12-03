package com.aramirezochoa.nyamnyam.screen.game.core.perception;

import com.aramirezochoa.nyamnyam.screen.game.core.CollisionWorld;
import com.aramirezochoa.nyamnyam.screen.game.core.EntityWorld;
import com.aramirezochoa.nyamnyam.screen.game.core.TerrainQueries;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.Entity;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.avatar.Avatar;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.avatar.enemy.Enemy;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.avatar.types.DirectionType;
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
                    || !candidate.getCollision().active) continue;
            if (canSee(terrain, eyeX, eyeY, direction, field, candidate.getCollision().bounds)) {
                output.add(candidate);
            }
        }
    }

    /**
     * Finds active entities visible from the observer's eye in the current area. The result
     * excludes the observer and replaces the contents of {@code output}; callers decide which
     * visible entities matter and must not treat this snapshot as lasting perception or memory.
     *
     * Reuse the same output array across observations. Each candidate can require several
     * terrain line checks, so schedule observations at a behavior-specific sensing interval
     * or when the situation changes instead of polling unconditionally every frame. Chaser,
     * for example, observes every {@code CHASER_SENSE_INTERVAL_SECONDS}.
     */
    public static void observe(CollisionWorld world, EntityWorld entities, Avatar observer,
                               float eyeX, float eyeY, DirectionType direction, VisionField field,
                               Array<Entity> output) {
        output.clear();
        addIfVisible(world, observer, entities.getMainAvatar(), eyeX, eyeY, direction, field, output);
        for (Enemy enemy : entities.getEnemies()) {
            addIfVisible(world, observer, enemy, eyeX, eyeY, direction, field, output);
        }
        for (Avatar creature : entities.getCreatures()) {
            addIfVisible(world, observer, creature, eyeX, eyeY, direction, field, output);
        }
        for (Avatar pet : entities.getPets()) {
            addIfVisible(world, observer, pet, eyeX, eyeY, direction, field, output);
        }
        for (Entity meal : entities.getFood()) {
            addIfVisible(world, observer, meal, eyeX, eyeY, direction, field, output);
        }
        for (Entity projectile : entities.getProjectiles()) {
            addIfVisible(world, observer, projectile, eyeX, eyeY, direction, field, output);
        }
        for (Entity bubble : entities.getBubbles()) {
            addIfVisible(world, observer, bubble, eyeX, eyeY, direction, field, output);
        }
        Enemy dark = entities.getDark();
        if (dark != null && !entities.getEnemies().contains(dark, true)) {
            addIfVisible(world, observer, dark, eyeX, eyeY, direction, field, output);
        }
    }

    private static void addIfVisible(CollisionWorld world, Avatar observer, Entity candidate,
                                     float eyeX, float eyeY, DirectionType direction, VisionField field,
                                     Array<Entity> output) {
        if (candidate != null && candidate != observer && candidate.isCollisionActive()
                && canSee(world, eyeX, eyeY, direction, field, candidate.getCollisionBounds())) {
            output.add(candidate);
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
