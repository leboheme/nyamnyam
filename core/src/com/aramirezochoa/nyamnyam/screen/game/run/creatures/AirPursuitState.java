package com.aramirezochoa.nyamnyam.screen.game.run.creatures;

import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorBehaviorState;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorStateSignal;
import com.aramirezochoa.nyamnyam.screen.game.run.ai.AiQueries;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Actor;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;

/** Follows reachable air waypoints at the creature's configured speed. */
final class AirPursuitState implements ActorBehaviorState<Actor, CreatureAction> {
    private final Vector2 waypoint = new Vector2();
    private Actor actor;

    @Override public CreatureAction key() { return CreatureAction.FLY; }
    @Override public void enter(Actor actor) { this.actor = actor; }

    @Override public ActorStateSignal update(float dt) {
        actor.getMotion().inertia.setZero();
        float speed = actor.getComponent(CreatureComponent.class).getWalkSpeed();
        if (dt > 0 && AiQueries.nextAirwayTileToPlayer(actor, waypoint)) {
            Rectangle bounds = actor.getCollision().bounds;
            waypoint.sub(bounds.x + bounds.width / 2, bounds.y + bounds.height / 2).scl(1 / dt).limit(speed);
        } else {
            waypoint.setZero();
        }
        AiQueries.steerAirMovement(actor, waypoint, dt, speed, waypoint);
        actor.getIntentComponent().getIntent().horizontal = waypoint.x / speed;
        actor.getMotion().velocity.y = waypoint.y;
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
