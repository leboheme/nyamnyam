package com.aramirezochoa.nyamnyam.screen.game.run.creatures;

import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorBehaviorState;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorStateMachine;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorStateSignal;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Actor;

/** Executes a forward gap jump or a vertical jump until landing. */
final class HopState implements ActorBehaviorState<Actor, CreatureAction> {
    private final ForwardJumpState gapJump;
    private final float gapHorizontalFactor;
    private Actor actor;
    private float riseSpeed;

    HopState(float gapJumpSpeed, float gapHorizontalFactor) {
        gapJump = new ForwardJumpState(gapJumpSpeed);
        this.gapHorizontalFactor = gapHorizontalFactor;
    }

    boolean startVerticalJump(ActorStateMachine<Actor, CreatureAction> states,
                              Actor actor, float jumpSpeed) {
        if (states.is(key())) return false;
        riseSpeed = jumpSpeed;
        if (states.transitionTo(key(), actor)) return true;
        riseSpeed = 0;
        return false;
    }

    @Override public CreatureAction key() { return CreatureAction.HOP; }

    @Override public void enter(Actor actor) {
        this.actor = actor;
        if (riseSpeed > 0) {
            actor.getIntentComponent().getIntent().horizontal = 0;
            actor.getMotion().velocity.y = riseSpeed;
        } else {
            gapJump.enter(actor);
            actor.getIntentComponent().getIntent().horizontal *= gapHorizontalFactor;
        }
    }

    @Override public ActorStateSignal update(float deltaTime) {
        if (riseSpeed > 0) return actor.getMotion().grounded ? ActorStateSignal.COMPLETE : ActorStateSignal.NONE;
        ActorStateSignal signal = gapJump.update(deltaTime);
        actor.getIntentComponent().getIntent().horizontal *= gapHorizontalFactor;
        return signal;
    }

    @Override public int movementSign() { return riseSpeed > 0 ? 0 : gapJump.movementSign(); }

    @Override public void exit() {
        if (riseSpeed == 0) gapJump.exit();
        actor = null;
        riseSpeed = 0;
    }
}
