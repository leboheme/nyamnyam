package com.aramirezochoa.nyamnyam.screen.game.run.creature;

import com.badlogic.gdx.math.MathUtils;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.avatar.types.DirectionType;

/** Reusable timed action with a fixed movement intent. */
final class TimedCreatureState implements CreatureBehaviorState {
    private final CreatureAction action;
    private final int movementSign;
    private final float minSeconds;
    private final float maxSeconds;
    private final boolean preserveFacing;
    private float remaining;

    TimedCreatureState(CreatureAction action, int movementSign, float minSeconds, float maxSeconds) {
        this(action, movementSign, minSeconds, maxSeconds, false);
    }

    TimedCreatureState(CreatureAction action, int movementSign, float minSeconds, float maxSeconds,
                       boolean preserveFacing) {
        this.action = action;
        this.movementSign = movementSign;
        this.minSeconds = minSeconds;
        this.maxSeconds = maxSeconds;
        this.preserveFacing = preserveFacing;
    }

    @Override public void enter(Creature creature) {
        remaining = MathUtils.random(minSeconds, maxSeconds);
    }

    @Override public CreatureStateSignal update(float deltaTime) {
        remaining -= deltaTime;
        return remaining <= 0 ? CreatureStateSignal.COMPLETE : CreatureStateSignal.NONE;
    }

    @Override public CreatureAction action() { return action; }
    @Override public int movementSign() { return movementSign; }
    @Override public DirectionType facingOverride(Creature creature) {
        return preserveFacing ? creature.getLookingAt() : null;
    }
}
