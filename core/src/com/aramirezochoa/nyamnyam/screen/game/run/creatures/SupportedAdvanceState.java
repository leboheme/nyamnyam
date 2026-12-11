package com.aramirezochoa.nyamnyam.screen.game.run.creatures;

import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorBehaviorState;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorStateSignal;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.DirectionType;
import com.aramirezochoa.nyamnyam.screen.game.run.ai.AiQueries;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Actor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Intent;

/** Walks in the current direction and reports completion when the next step is blocked or unsupported. */
final class SupportedAdvanceState implements ActorBehaviorState<Actor, CreatureAction> {
    private final CreatureAction key;
    private final float speedFactor;
    private Actor actor;

    SupportedAdvanceState(CreatureAction key, float speedFactor) {
        this.key = key;
        this.speedFactor = speedFactor;
    }

    @Override public CreatureAction key() { return key; }
    @Override public void enter(Actor actor) { this.actor = actor; }
    @Override public void exit() { actor = null; }

    @Override
    public ActorStateSignal update(float dt) {
        if (!actor.getMotion().grounded) return ActorStateSignal.NONE;
        Intent intent = actor.getIntentComponent().getIntent();
        float step = actor.getComponent(CreatureComponent.class).getWalkSpeed() * speedFactor * dt;
        if (AiQueries.hasWallAhead(actor, intent.facing, step) || !AiQueries.hasGroundAhead(actor, intent.facing, step))
            return ActorStateSignal.COMPLETE;
        intent.horizontal = (intent.facing == DirectionType.RIGHT ? 1 : -1) * speedFactor;
        return ActorStateSignal.NONE;
    }

    @Override public int movementSign() {
        return actor == null ? 0 : (int) Math.signum(actor.getIntentComponent().getIntent().horizontal);
    }
}
