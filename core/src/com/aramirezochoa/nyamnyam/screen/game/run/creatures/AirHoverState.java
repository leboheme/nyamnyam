package com.aramirezochoa.nyamnyam.screen.game.run.creatures;

import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorBehaviorState;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorStateSignal;
import com.aramirezochoa.nyamnyam.screen.game.run.ai.AiQueries;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Actor;
import com.badlogic.gdx.math.Vector2;

/** A stationary flyer that steers away from nearby members of its family. */
final class AirHoverState implements ActorBehaviorState<Actor, CreatureAction> {
    private final Vector2 velocity = new Vector2();
    private Actor actor;

    @Override public CreatureAction key() { return CreatureAction.THINK; }
    @Override public void enter(Actor actor) { this.actor = actor; }

    @Override public ActorStateSignal update(float dt) {
        actor.getMotion().inertia.setZero();
        float speed = actor.getComponent(CreatureComponent.class).getWalkSpeed();
        velocity.setZero();
        AiQueries.steerAirMovement(actor, velocity, dt, speed, velocity);
        actor.getIntentComponent().getIntent().horizontal = velocity.x / speed;
        actor.getMotion().velocity.y = velocity.y;
        return ActorStateSignal.NONE;
    }

    @Override public int movementSign() {
        return actor == null ? 0 : (int) Math.signum(actor.getIntentComponent().getIntent().horizontal);
    }

    @Override public void exit() {
        actor.getIntentComponent().getIntent().horizontal = 0;
        actor.getMotion().velocity.y = 0;
        actor = null;
    }
}
