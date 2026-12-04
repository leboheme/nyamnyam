package com.aramirezochoa.nyamnyam.screen.game.run.creatures;

import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorBehaviorState;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorStateSignal;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeActor;
import com.badlogic.gdx.math.MathUtils;

/** Supplies a movement sign or pause, optionally with a timer that runs while grounded. */
final class MovementState<A> implements ActorBehaviorState<RuntimeActor, A> {
    private final A action;
    private final int movementSign;
    private final float minSeconds;
    private final float maxSeconds;
    private RuntimeActor actor;
    private float remaining;

    MovementState(A action, int movementSign) {
        this(action, movementSign, 0, 0);
    }

    MovementState(A action, int movementSign, float minSeconds, float maxSeconds) {
        this.action = action;
        this.movementSign = movementSign;
        this.minSeconds = minSeconds;
        this.maxSeconds = maxSeconds;
    }

    @Override public void enter(RuntimeActor actor) {
        this.actor = actor;
        remaining = maxSeconds > 0 ? MathUtils.random(minSeconds, maxSeconds) : 0;
    }

    @Override public void exit() { actor = null; }

    @Override public ActorStateSignal update(float deltaTime) {
        if (maxSeconds <= 0 || !actor.getMotion().grounded) return ActorStateSignal.NONE;
        remaining -= deltaTime;
        return remaining <= 0 ? ActorStateSignal.COMPLETE : ActorStateSignal.NONE;
    }

    @Override public A key() { return action; }
    @Override public int movementSign() { return movementSign; }
}
