package com.aramirezochoa.nyamnyam.screen.game.run.creatures;

import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorBehaviorState;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorStateSignal;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.DirectionType;
import com.aramirezochoa.nyamnyam.screen.game.run.ai.AiQueries;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Actor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Intent;

/** Advances in a fixed direction until blocked, timed out or landing after losing required footing. */
final class ChargeState implements ActorBehaviorState<Actor, CreatureAction> {
    private final float speedFactor;
    private final float duration;
    private final boolean requiresGround;
    private Actor actor;
    private float remaining;
    private boolean falling;

    ChargeState(float speedFactor, float duration, boolean requiresGround) {
        this.speedFactor = speedFactor;
        this.duration = duration;
        this.requiresGround = requiresGround;
    }

    @Override public CreatureAction key() { return CreatureAction.CHARGE; }

    @Override public void enter(Actor actor) {
        this.actor = actor;
        remaining = duration;
        falling = false;
    }

    @Override public void exit() { actor = null; }

    @Override public ActorStateSignal update(float dt) {
        if (!hasRequiredFooting()) falling = true;
        if ((falling && hasRequiredFooting()) || (remaining <= 0 && !falling)) return ActorStateSignal.COMPLETE;
        // The warning ends at rest. Only check the result after a charge step has run.
        if (remaining < duration && actor.getMotion().velocity.x == 0) return ActorStateSignal.COMPLETE;
        Intent intent = actor.getIntentComponent().getIntent();
        float currentSpeedFactor = falling ? speedFactor * 0.5f : speedFactor;
        float step = actor.getComponent(CreatureComponent.class).getWalkSpeed() * currentSpeedFactor * dt;
        if (AiQueries.hasWallAhead(actor, intent.facing, step)) return ActorStateSignal.COMPLETE;
        remaining -= dt;
        intent.horizontal = intent.facing == DirectionType.RIGHT ? currentSpeedFactor : -currentSpeedFactor;
        return ActorStateSignal.NONE;
    }

    boolean hasRequiredFooting() { return !requiresGround || actor.getMotion().grounded; }

    @Override public int movementSign() {
        return actor == null ? 0 : (int) Math.signum(actor.getIntentComponent().getIntent().horizontal);
    }
}
