package com.aramirezochoa.nyamnyam.screen.game.run.creatures;

import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorBehaviorState;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorStateSignal;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.DirectionType;
import com.aramirezochoa.nyamnyam.screen.game.run.ai.AiTerrainQueries;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeActor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeIntent;

/** Walks in the current direction and reports completion when the next step is blocked or unsupported. */
final class SupportedAdvanceState implements ActorBehaviorState<RuntimeActor, CreatureAction> {
    private final CreatureAction key;
    private final float speedFactor;
    private RuntimeActor actor;

    SupportedAdvanceState(CreatureAction key, float speedFactor) {
        this.key = key;
        this.speedFactor = speedFactor;
    }

    @Override public CreatureAction key() { return key; }
    @Override public void enter(RuntimeActor actor) { this.actor = actor; }
    @Override public void exit() { actor = null; }

    @Override
    public ActorStateSignal update(float dt) {
        if (!actor.getMotion().grounded) return ActorStateSignal.NONE;
        RuntimeIntent intent = actor.getIntentComponent().getIntent();
        float step = actor.getComponent(RuntimeCreatureComponent.class).getWalkSpeed() * speedFactor * dt;
        if (AiTerrainQueries.hasWallAhead(actor, intent.facing, step) || !AiTerrainQueries.hasGroundAhead(actor, intent.facing, step))
            return ActorStateSignal.COMPLETE;
        intent.horizontal = (intent.facing == DirectionType.RIGHT ? 1 : -1) * speedFactor;
        return ActorStateSignal.NONE;
    }

    @Override public int movementSign() {
        return actor == null ? 0 : (int) Math.signum(actor.getIntentComponent().getIntent().horizontal);
    }
}
