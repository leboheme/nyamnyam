package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.aramirezochoa.nyamnyam.screen.game.core.entity.avatar.types.DirectionType;

/** Per-frame intention produced by a runtime behavior and consumed by systems. */
public final class RuntimeIntent {
    public float horizontal;
    public boolean jump;
    public boolean action;
    public DirectionType facing;

    public void clear() {
        horizontal = 0;
        jump = false;
        action = false;
    }
}
