package com.aramirezochoa.nyamnyam.screen.game.run.creatures;

import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorBehaviorState;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorStateSignal;
import com.aramirezochoa.nyamnyam.screen.game.run.ai.AiQueries;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Actor;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;

/** A brief straight flight toward the player position sampled on entry. */
final class AirChargeState implements ActorBehaviorState<Actor, CreatureAction> {
    private final float duration;
    private final float speedFactor;
    private final Vector2 direction = new Vector2();
    private Actor actor;
    private float remaining;

    AirChargeState(float duration, float speedFactor) {
        this.duration = duration;
        this.speedFactor = speedFactor;
    }

    @Override public CreatureAction key() { return CreatureAction.CHARGE; }

    @Override public void enter(Actor actor) {
        this.actor = actor;
        remaining = duration;
        if (AiQueries.playerCenter(direction)) {
            Rectangle bounds = actor.getCollision().bounds;
            direction.sub(bounds.x + bounds.width / 2, bounds.y + bounds.height / 2).nor();
        } else direction.setZero();
        advance();
    }

    @Override public ActorStateSignal update(float dt) {
        remaining -= dt;
        Vector2 velocity = actor.getMotion().velocity;
        boolean blocked = (Math.abs(direction.x) > 0.001f && velocity.x == 0)
                || (Math.abs(direction.y) > 0.001f && velocity.y == 0);
        if (remaining <= 0 || direction.isZero() || blocked) return ActorStateSignal.COMPLETE;
        advance();
        return ActorStateSignal.NONE;
    }

    private void advance() {
        actor.getIntentComponent().getIntent().horizontal = direction.x * speedFactor;
        actor.getMotion().velocity.y = direction.y * speedFactor * actor.getComponent(CreatureComponent.class).getWalkSpeed();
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
