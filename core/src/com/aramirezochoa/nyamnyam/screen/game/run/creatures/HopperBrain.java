package com.aramirezochoa.nyamnyam.screen.game.run.creatures;

import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorStateMachine;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorStateSignal;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.DirectionType;
import com.aramirezochoa.nyamnyam.screen.game.run.ai.AiQueries;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Actor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Intent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.VisionDebugComponent;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.*;

/** Patrols supported terrain and attacks nearby players with a forward jump. */
final class HopperBrain implements CreatureBrain {
    private final SupportedAdvanceState patrol = new SupportedAdvanceState(CreatureAction.PATROL, 1);
    private final WaitState windup = new WaitState(CreatureAction.BITE_WARNING, HOPPER_ATTACK_WINDUP_SECONDS);
    private final HopState hop = new HopState(
            HOPPER_ATTACK_JUMP_SPEED, HOPPER_ATTACK_HORIZONTAL_SPEED / HOPPER_WALK_SPEED);
    private final WaitState recovery = new WaitState(CreatureAction.RECOVER, HOPPER_ATTACK_RECOVERY_SECONDS);

    @Override
    public void init(Actor actor, ActorStateMachine<Actor, CreatureAction> states) {
        states.register(patrol.key(), patrol);
        states.register(windup.key(), windup);
        states.register(hop.key(), hop);
        states.register(recovery.key(), recovery);
        states.onEnd(hop.key(), recovery.key());
        states.onEnd(recovery.key(), patrol.key());
    }

    @Override
    public void update(Actor actor, ActorStateMachine<Actor, CreatureAction> states, float dt) {
        VisionDebugComponent vision = actor.getComponent(VisionDebugComponent.class);
        if (actor.getMotion().grounded && states.is(patrol.key())) {
            advance(actor, states, vision, dt);
        } else if (states.update(actor, dt) == ActorStateSignal.COMPLETE && states.is(windup.key())) {
            states.transitionTo(actor.getMotion().grounded ? hop.key() : patrol.key(), actor);
        }
        vision.setDirection(actor.getIntentComponent().getIntent().facing);
    }

    @Override
    public boolean onHit(Actor actor, ActorStateMachine<Actor, CreatureAction> states, Actor source) {
        return states.is(recovery.key());
    }

    private void advance(Actor actor, ActorStateMachine<Actor, CreatureAction> states,
                         VisionDebugComponent vision, float dt) {
        Intent intent = actor.getIntentComponent().getIntent();
        boolean visibleAhead = AiQueries.canSeePlayer(actor, intent.facing,
                vision.getField(), vision.getEyeHeightFraction());
        DirectionType detectedDirection = visibleAhead ? intent.facing : intent.facing.flip();
        if (visibleAhead || AiQueries.canSeePlayer(actor, detectedDirection,
                vision.getField(), vision.getEyeHeightFraction())) {
            float gap = AiQueries.platformBodyGapToPlayer(actor);
            if (gap >= 0 && gap < HOPPER_ATTACK_RANGE_METERS) {
                intent.facing = detectedDirection;
                states.transitionTo(windup.key(), actor);
                return;
            }
        }
        if (states.update(actor, dt) == ActorStateSignal.COMPLETE) {
            intent.facing = intent.facing.flip();
        }
    }
}
