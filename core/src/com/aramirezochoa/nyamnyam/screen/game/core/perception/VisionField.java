package com.aramirezochoa.nyamnyam.screen.game.core.perception;

/** Immutable horizontal triangular field. Range is forward depth, not radial distance. */
public final class VisionField {
    public static final int SAMPLE_COUNT = 5;
    public final float range, slope;
    public final int requiredVisibleSamples;

    public VisionField(float range, float halfAngleDegrees, int requiredVisibleSamples) {
        if (!(range > 0) || !(halfAngleDegrees > 0 && halfAngleDegrees < 90)
                || requiredVisibleSamples < 1 || requiredVisibleSamples > SAMPLE_COUNT) {
            throw new IllegalArgumentException("Invalid vision field");
        }
        this.range = range;
        this.slope = (float) Math.tan(Math.toRadians(halfAngleDegrees));
        this.requiredVisibleSamples = requiredVisibleSamples;
    }
}
