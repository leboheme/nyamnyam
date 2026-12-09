package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;

/** Narrow phase for placed combat shapes. */
final class CombatOverlap {
    private CombatOverlap() { }

    static boolean overlaps(CombatShape.Placed attack, CombatShape.Placed target, float minOverlap) {
        Rectangle a = attack.bounds;
        Rectangle b = target.bounds;
        float left = Math.max(a.x, b.x);
        float right = Math.min(a.x + a.width, b.x + b.width);
        float bottom = Math.max(a.y, b.y);
        float top = Math.min(a.y + a.height, b.y + b.height);
        if (right <= left || top <= bottom) return false;

        if (attack.kind == CombatShape.Kind.RECTANGLE && target.kind == CombatShape.Kind.RECTANGLE) {
            return (right - left) * (top - bottom) > minOverlap * Math.min(a.area(), b.area());
        }
        CombatShape.Placed rounded = attack.kind == CombatShape.Kind.ROUNDED_FRONT ? attack : target;
        if (attack.kind == target.kind) throw new IllegalArgumentException("Expected a rectangular combat zone");

        // The clipped intersection lies in the forward half. Its nearest point to the
        // centre of the base must penetrate the ellipse in radius-normalised coordinates.
        float baseX = rounded.frontBaseX();
        float centerY = rounded.centerY();
        float dx = (MathUtils.clamp(baseX, left, right) - baseX) / rounded.bounds.width;
        float dy = (MathUtils.clamp(centerY, bottom, top) - centerY) / (rounded.bounds.height / 2f);
        return dx * dx + dy * dy < 1f;
    }
}
