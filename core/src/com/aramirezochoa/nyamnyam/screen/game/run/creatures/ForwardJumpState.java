package com.aramirezochoa.nyamnyam.screen.game.run.creatures;

import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorBehaviorState;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorStateSignal;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.DirectionType;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Actor;

final class ForwardJumpState implements ActorBehaviorState<Actor, CreatureAction> {
    private final float jumpSpeed;
    private Actor actor;
    private int direction;

    ForwardJumpState(float jumpSpeed) { this.jumpSpeed = jumpSpeed; }

    @Override public CreatureAction key() { return CreatureAction.HOP; }
    @Override public int movementSign() { return actor == null ? 0 : direction; }

    @Override
    public void enter(Actor actor) {
        this.actor = actor;
        direction = actor.getIntentComponent().getIntent().facing == DirectionType.RIGHT ? 1 : -1;
        actor.getIntentComponent().getIntent().horizontal = direction;
        actor.getMotion().velocity.y = jumpSpeed;
    }

    @Override public void exit() { actor = null; }

    @Override
    public ActorStateSignal update(float dt) {
        if (actor.getMotion().grounded) return ActorStateSignal.COMPLETE;
        actor.getIntentComponent().getIntent().horizontal = direction;
        return ActorStateSignal.NONE;
    }
}
