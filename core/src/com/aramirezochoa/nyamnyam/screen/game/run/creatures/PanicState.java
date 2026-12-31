package com.aramirezochoa.nyamnyam.screen.game.run.creatures;

import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorBehaviorState;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorStateSignal;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.DirectionType;
import com.aramirezochoa.nyamnyam.screen.game.run.ai.AiQueries;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Actor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Intent;
import com.badlogic.gdx.math.Rectangle;

/** Runs away from an impact for a fixed time, turning at walls and crossing edges. */
final class PanicState implements ActorBehaviorState<Actor, CreatureAction> {
    private final float duration;
    private final float speedFactor;
    private Actor actor;
    private float remaining;

    PanicState(float duration, float speedFactor) {
        this.duration = duration;
        this.speedFactor = speedFactor;
    }

    void fleeFrom(Actor actor, Actor source) {
        Rectangle other = source.getCollision().bounds;
        Rectangle body = actor.getCollision().bounds;
        float offset = other.x + other.width / 2 - (body.x + body.width / 2);
        Intent intent = actor.getIntentComponent().getIntent();
        intent.facing = offset == 0 ? intent.facing.flip() : offset < 0 ? DirectionType.RIGHT : DirectionType.LEFT;
    }

    @Override public CreatureAction key() { return CreatureAction.PANIC; }

    @Override public void enter(Actor actor) {
        this.actor = actor;
        remaining = duration;
        actor.getIntentComponent().getIntent().horizontal = 0;
    }

    @Override public void exit() { actor = null; }

    @Override public ActorStateSignal update(float dt) {
        remaining -= dt;
        if (remaining <= 0 && actor.getMotion().grounded) return ActorStateSignal.COMPLETE;
        Intent intent = actor.getIntentComponent().getIntent();
        float currentSpeedFactor = actor.getMotion().grounded ? speedFactor : speedFactor * 0.5f;
        float step = actor.getComponent(CreatureComponent.class).getWalkSpeed() * currentSpeedFactor * dt;
        if (AiQueries.hasWallAhead(actor, intent.facing, step)) {
            intent.facing = intent.facing.flip();
            if (AiQueries.hasWallAhead(actor, intent.facing, step)) return ActorStateSignal.NONE;
        }
        intent.horizontal = intent.facing == DirectionType.RIGHT ? currentSpeedFactor : -currentSpeedFactor;
        return ActorStateSignal.NONE;
    }

    @Override public int movementSign() {
        return actor == null ? 0 : (int) Math.signum(actor.getIntentComponent().getIntent().horizontal);
    }
}
