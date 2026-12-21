package com.aramirezochoa.nyamnyam.screen.game.run.creatures;

import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorStateMachine;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorStateSignal;
import com.aramirezochoa.nyamnyam.screen.game.run.ai.AiQueries;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Actor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Intent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.VisionDebugComponent;
import com.badlogic.gdx.math.MathUtils;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.*;

/** Alternates walking and pauses, pursuing the player only while visible. */
final class BoofBrain implements CreatureBrain {
    private final SupportedAdvanceState patrol = new SupportedAdvanceState(CreatureAction.PATROL, 1);
    private final SupportedAdvanceState chase = new SupportedAdvanceState(
            CreatureAction.CHASE, BOOF_CHASE_SPEED / BOOF_WALK_SPEED);
    private final ThinkState think = new ThinkState(this::turnAround);
    private float walkRemaining;

    @Override public void init(Actor actor, ActorStateMachine<Actor, CreatureAction> states) {
        states.register(patrol.key(), patrol);
        states.register(think.key(), think);
        states.register(chase.key(), chase);
        states.onEnd(think.key(), patrol.key());
        resetWalk();
    }

    @Override public void update(Actor actor, ActorStateMachine<Actor, CreatureAction> states,
                                 float deltaTime) {
        if (!actor.getMotion().grounded) return;

        Intent intent = actor.getIntentComponent().getIntent();
        VisionDebugComponent vision = actor.getComponent(VisionDebugComponent.class);
        boolean visible = AiQueries.canSeePlayer(actor, intent.facing,
                vision.getField(), vision.getEyeHeightFraction());
        if (visible) {
            states.transitionTo(chase.key(), actor);
        } else if (states.is(chase.key())) {
            resetWalk();
            states.transitionTo(patrol.key(), actor);
        }

        if (states.is(patrol.key())) {
            walkRemaining -= deltaTime;
            if (walkRemaining <= 0 || states.update(actor, deltaTime) == ActorStateSignal.COMPLETE) {
                states.transitionTo(think.key(), actor);
            }
        } else if (states.update(actor, deltaTime) == ActorStateSignal.COMPLETE) {
            states.transitionTo(think.key(), actor);
        }
        vision.setDirection(intent.facing);
    }

    private void turnAround(Actor actor) {
        Intent intent = actor.getIntentComponent().getIntent();
        intent.facing = intent.facing.flip();
        resetWalk();
    }

    private void resetWalk() {
        walkRemaining = MathUtils.random(BOOF_WALK_MIN_SECONDS, BOOF_WALK_MAX_SECONDS);
    }
}
