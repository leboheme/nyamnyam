package com.aramirezochoa.nyamnyam.screen.game.run.creatures;

import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorStateMachine;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeActor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeAttackBox;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.*;

/** Orchestrates Walker B's patrol and bite charge. */
final class WalkerBBrain implements CreatureBrain {
    private final PatrolState patrol = new PatrolState(WALKER_MOVE_MIN_SECONDS, WALKER_MOVE_MAX_SECONDS,
            WALKER_OBSERVE_SIDE_SECONDS);
    private final BiteChargeState charge = new BiteChargeState(
            new ChargeState(WALKER_RUN_SPEED_FACTOR, Float.POSITIVE_INFINITY, true), RuntimeAttackBox.body());

    @Override public void init(RuntimeActor actor, ActorStateMachine<RuntimeActor, CreatureAction> states) {
        states.register(patrol.key(), patrol);
        states.register(charge.key(), charge);
        states.onEnd(charge.key(), patrol.key());
    }

    @Override public boolean onHit(RuntimeActor actor, ActorStateMachine<RuntimeActor, CreatureAction> states,
                                   RuntimeActor source) {
        return states.is(charge.key()) || charge(actor, states, source);
    }

    @Override public void onWear(RuntimeActor actor, ActorStateMachine<RuntimeActor, CreatureAction> states,
                                 RuntimeActor source, float remaining) {
        charge(actor, states, source);
    }

    private boolean charge(RuntimeActor actor, ActorStateMachine<RuntimeActor, CreatureAction> states,
                           RuntimeActor source) {
        if (source == null || !states.is(patrol.key())) return false;
        charge.aimAt(source);
        return states.transitionTo(charge.key(), actor);
    }
}
