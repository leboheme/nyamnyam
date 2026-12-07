package com.aramirezochoa.nyamnyam.screen.game.run.creatures;

import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorBehaviorState;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorStateSignal;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.DirectionType;
import com.aramirezochoa.nyamnyam.screen.game.run.ai.AiQueries;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeActor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeIntent;
import com.badlogic.gdx.math.Rectangle;

/** Charges toward a fixed X until arrival, a wall or loss of footing. */
final class ChargeState implements ActorBehaviorState<RuntimeActor, CreatureAction> {
    private final float speedFactor;
    private RuntimeActor actor;
    private float targetX;

    ChargeState(float speedFactor) { this.speedFactor = speedFactor; }

    void aimAt(RuntimeActor source) { targetX = centerX(source); }

    @Override public CreatureAction key() { return CreatureAction.CHARGE; }

    @Override public void enter(RuntimeActor actor) {
        this.actor = actor;
        float offset = targetX - centerX(actor);
        if (offset != 0) actor.getIntentComponent().getIntent().facing = offset < 0 ? DirectionType.LEFT : DirectionType.RIGHT;
    }

    @Override public void exit() { actor = null; }

    @Override public ActorStateSignal update(float dt) {
        if (!actor.getMotion().grounded) return ActorStateSignal.COMPLETE;
        RuntimeIntent intent = actor.getIntentComponent().getIntent();
        float sign = intent.facing == DirectionType.RIGHT ? 1 : -1;
        float distance = (targetX - centerX(actor)) * sign;
        float normalStep = actor.getComponent(RuntimeCreatureComponent.class).getWalkSpeed() * dt;
        if (distance <= 0.01f || normalStep <= 0) return ActorStateSignal.COMPLETE;
        float step = Math.min(distance, normalStep * speedFactor);
        if (AiQueries.createContext(actor).hasWallAhead(intent.facing, step)) return ActorStateSignal.COMPLETE;
        intent.horizontal = sign * step / normalStep;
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
