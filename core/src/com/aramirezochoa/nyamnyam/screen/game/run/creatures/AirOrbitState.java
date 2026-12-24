package com.aramirezochoa.nyamnyam.screen.game.run.creatures;

import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorBehaviorState;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorStateSignal;
import com.aramirezochoa.nyamnyam.screen.game.run.ai.AiQueries;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Actor;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.MOSQUITO_LEADER_SPEED;

/** Leads through the air graph or flies directly to a moving orbit place through terrain. */
final class AirOrbitState implements ActorBehaviorState<Actor, CreatureAction> {
    private final RedFlySwarm swarm;
    private final Vector2 velocity = new Vector2();
    private Actor actor;

    AirOrbitState(RedFlySwarm swarm) {
        this.swarm = swarm;
    }

    @Override public CreatureAction key() { return CreatureAction.FLY; }
    @Override public void enter(Actor actor) { this.actor = actor; }

    @Override public ActorStateSignal update(float dt) {
        actor.getMotion().inertia.setZero();
        float speed = actor.getComponent(CreatureComponent.class).getWalkSpeed();
        if (dt > 0) {
            if (swarm.isLeader(actor)) {
                if (AiQueries.nextAirwayTileToPlayer(actor, velocity)) aim(dt, MOSQUITO_LEADER_SPEED);
                else velocity.setZero();
            } else if (swarm.orbitPoint(actor, velocity)) {
                aim(dt, speed);
            } else velocity.setZero();
        } else velocity.setZero();
        actor.getIntentComponent().getIntent().horizontal = velocity.x / speed;
        actor.getMotion().velocity.y = velocity.y;
        return ActorStateSignal.NONE;
    }

    private void aim(float dt, float speed) {
        Rectangle body = actor.getCollision().bounds;
        velocity.sub(body.x + body.width / 2, body.y + body.height / 2).scl(1 / dt).limit(speed);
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
