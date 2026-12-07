package com.aramirezochoa.nyamnyam.screen.game.run.creatures;

import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorBehaviorState;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorStateSignal;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.DirectionType;
import com.aramirezochoa.nyamnyam.screen.game.run.ai.AiQueries;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeActor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeIntent;
import com.badlogic.gdx.math.Rectangle;

/** Charges toward the impact source until a wall or loss of footing. */
final class ChargeState implements ActorBehaviorState<RuntimeActor, CreatureAction> {
    private final float speedFactor;
    private RuntimeActor actor;
    private float sourceX;

    ChargeState(float speedFactor) { this.speedFactor = speedFactor; }

    void aimAt(RuntimeActor source) { sourceX = centerX(source); }

    @Override public CreatureAction key() { return CreatureAction.CHARGE; }

    @Override public void enter(RuntimeActor actor) {
        this.actor = actor;
        float offset = sourceX - centerX(actor);
        if (offset != 0) actor.getIntentComponent().getIntent().facing = offset < 0 ? DirectionType.LEFT : DirectionType.RIGHT;
    }

    @Override public void exit() { actor = null; }

    @Override public ActorStateSignal update(float dt) {
        if (!actor.getMotion().grounded) return ActorStateSignal.COMPLETE;
        RuntimeIntent intent = actor.getIntentComponent().getIntent();
        float step = actor.getComponent(RuntimeCreatureComponent.class).getWalkSpeed() * speedFactor * dt;
        if (AiQueries.createContext(actor).hasWallAhead(intent.facing, step)) return ActorStateSignal.COMPLETE;
        intent.horizontal = intent.facing == DirectionType.RIGHT ? speedFactor : -speedFactor;
        return ActorStateSignal.NONE;
    }

    @Override public int movementSign() {
        return actor == null ? 0 : (int) Math.signum(actor.getIntentComponent().getIntent().horizontal);
    }

    private static float centerX(RuntimeActor actor) {
        Rectangle bounds = actor.getCollision().bounds;
        return bounds.x + bounds.width / 2;
    }
}
