package com.aramirezochoa.nyamnyam.screen.game.run.creatures;

import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorStateMachine;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorStateSignal;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Actor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Intent;
import com.badlogic.gdx.math.MathUtils;
import java.util.function.Consumer;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.*;

/** Walks on supported terrain, then warns and fires on a repeating timer. */
final class FollBrain implements CreatureBrain {
    private final SupportedAdvanceState patrol = new SupportedAdvanceState(CreatureAction.PATROL, 1);
    private final WaitState warning = new WaitState(CreatureAction.SHOT_WARNING, FOLL_SHOT_WARNING_SECONDS);
    private final WaitState fire = new WaitState(CreatureAction.FIRE, FOLL_SHOT_RECOVERY_SECONDS);
    private final Consumer<Actor> shoot;
    private float walkRemaining;

    FollBrain(Consumer<Actor> shoot) { this.shoot = shoot; }

    @Override public void init(Actor actor, ActorStateMachine<Actor, CreatureAction> states) {
        states.register(patrol.key(), patrol);
        states.register(warning.key(), warning);
        states.register(fire.key(), fire);
        resetWalk();
    }

    @Override public void update(Actor actor, ActorStateMachine<Actor, CreatureAction> states, float dt) {
        if (!actor.getMotion().grounded) return;
        if (states.is(patrol.key())) {
            walkRemaining -= dt;
            if (walkRemaining <= 0) {
                resetWalk();
                states.transitionTo(warning.key(), actor);
            } else if (states.update(actor, dt) == ActorStateSignal.COMPLETE) {
                Intent intent = actor.getIntentComponent().getIntent();
                intent.facing = intent.facing.flip();
            }
        } else if (states.update(actor, dt) == ActorStateSignal.COMPLETE) {
            if (states.is(warning.key())) {
                if (states.transitionTo(fire.key(), actor)) shoot.accept(actor);
            } else {
                states.transitionTo(patrol.key(), actor);
            }
        }
    }

    private void resetWalk() {
        walkRemaining = MathUtils.random(FOLL_WALK_MIN_SECONDS, FOLL_WALK_MAX_SECONDS);
    }
}
