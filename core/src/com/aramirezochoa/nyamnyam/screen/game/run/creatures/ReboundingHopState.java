package com.aramirezochoa.nyamnyam.screen.game.run.creatures;

import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorBehaviorState;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorStateSignal;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.DirectionType;
import com.aramirezochoa.nyamnyam.screen.game.run.ai.AiQueries;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Actor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Intent;

/** Executes a hop, reversing horizontal movement when terrain blocks the way. */
final class ReboundingHopState implements ActorBehaviorState<Actor, CreatureAction> {
    private final float jumpSpeed;
    private Actor actor;

    ReboundingHopState(float jumpSpeed) { this.jumpSpeed = jumpSpeed; }

    @Override public CreatureAction key() { return CreatureAction.HOP; }

    @Override public void enter(Actor actor) {
        this.actor = actor;
        actor.getMotion().velocity.y = jumpSpeed;
        move(0);
    }

    @Override public ActorStateSignal update(float dt) {
        if (actor.getMotion().grounded) return ActorStateSignal.COMPLETE;
        move(actor.getComponent(CreatureComponent.class).getWalkSpeed() * dt);
        return ActorStateSignal.NONE;
    }

    private void move(float distance) {
        Intent intent = actor.getIntentComponent().getIntent();
        if (AiQueries.hasWallAhead(actor, intent.facing, distance)) {
            DirectionType opposite = intent.facing.flip();
            if (AiQueries.hasWallAhead(actor, opposite, distance)) {
                intent.horizontal = 0;
                return;
            }
            intent.facing = opposite;
        }
        intent.horizontal = intent.facing == DirectionType.RIGHT ? 1 : -1;
    }

    @Override public int movementSign() {
        return actor == null ? 0 : (int) Math.signum(actor.getIntentComponent().getIntent().horizontal);
    }

    @Override public void exit() { actor = null; }
}
