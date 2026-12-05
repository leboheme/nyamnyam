package com.aramirezochoa.nyamnyam.screen.game.run.creatures;

import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorBehaviorState;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorStateSignal;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeActor;
import com.badlogic.gdx.math.MathUtils;

/** Lets Walker scan both sides during one grounded observation pause. */
final class WalkerObserveState implements ActorBehaviorState<RuntimeActor, CreatureAction> {
    private final Runnable turn;
    private RuntimeActor actor;
    private float remaining;
    private float secondSideSeconds;
    private boolean turned;
    private boolean afterScare;

    WalkerObserveState(Runnable turn) { this.turn = turn; }

    void followScare() { afterScare = true; }

    boolean isAfterScare() { return afterScare; }

    @Override public void enter(RuntimeActor actor) {
        this.actor = actor;
        remaining = MathUtils.random(0.8f, 1.8f);
        secondSideSeconds = remaining / 2;
        turned = false;
    }

    @Override public void exit() {
        actor = null;
        afterScare = false;
    }

    @Override public ActorStateSignal update(float deltaTime) {
        if (!actor.getMotion().grounded) return ActorStateSignal.NONE;
        remaining -= deltaTime;
        if (!turned && remaining <= secondSideSeconds) {
            turned = true;
            turn.run();
        }
        return remaining <= 0 ? ActorStateSignal.COMPLETE : ActorStateSignal.NONE;
    }

    @Override public CreatureAction key() { return CreatureAction.OBSERVE; }
    @Override public int movementSign() { return 0; }
}
