package com.aramirezochoa.nyamnyam.screen.game.run.creatures;

import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorStateMachine;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorStateSignal;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Actor;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.BANQUI_HOP_VERTICAL_SPEED;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.BANQUI_LANDING_PAUSE_SECONDS;

/** Repeats forward hops with a short pause on the ground. */
final class BanquiBrain implements CreatureBrain {
    private final WaitState pause = new WaitState(CreatureAction.RECOVER, BANQUI_LANDING_PAUSE_SECONDS);
    private final ReboundingHopState hop = new ReboundingHopState(BANQUI_HOP_VERTICAL_SPEED);

    @Override public void init(Actor actor, ActorStateMachine<Actor, CreatureAction> states) {
        states.register(pause.key(), pause);
        states.register(hop.key(), hop);
        states.onEnd(hop.key(), pause.key());
    }

    @Override public void update(Actor actor, ActorStateMachine<Actor, CreatureAction> states, float dt) {
        if (states.is(pause.key()) && !actor.getMotion().grounded) return;
        if (states.update(actor, dt) == ActorStateSignal.COMPLETE && states.is(pause.key())) {
            states.transitionTo(hop.key(), actor);
        }
    }
}
