package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.aramirezochoa.nyamnyam.screen.game.core.entity.avatar.types.DirectionType;
import com.aramirezochoa.nyamnyam.screen.game.core.perception.VisionField;

/** Read-only presentation of an actor's potential sight cone for the F10 overlay. */
public final class RuntimeVisionDebugComponent implements RuntimeComponent {
    private final VisionField field;
    private final float eyeHeightFraction;
    private DirectionType direction = DirectionType.RIGHT;

    public RuntimeVisionDebugComponent(VisionField field, float eyeHeightFraction) {
        this.field = field;
        this.eyeHeightFraction = eyeHeightFraction;
    }

    public VisionField getField() { return field; }
    public float getEyeHeightFraction() { return eyeHeightFraction; }
    public DirectionType getDirection() { return direction; }
    public void setDirection(DirectionType direction) { this.direction = direction; }
}
