package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.aramirezochoa.nyamnyam.screen.game.run.actor.DirectionType;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.VisionField;

/** Read-only presentation of an actor's potential sight cone for the F10 overlay. */
public final class VisionDebugComponent implements ActorComponent {
    private final VisionField field;
    private final float eyeHeightFraction;
    private final boolean bilateral;
    private DirectionType direction = DirectionType.RIGHT;

    public VisionDebugComponent(VisionField field, float eyeHeightFraction, boolean bilateral) {
        this.field = field;
        this.eyeHeightFraction = eyeHeightFraction;
        this.bilateral = bilateral;
    }

    public VisionField getField() { return field; }
    public float getEyeHeightFraction() { return eyeHeightFraction; }
    public boolean isBilateral() { return bilateral; }
    public DirectionType getDirection() { return direction; }
    public void setDirection(DirectionType direction) { this.direction = direction; }
}
