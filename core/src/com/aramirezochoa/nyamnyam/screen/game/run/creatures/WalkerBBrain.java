package com.aramirezochoa.nyamnyam.screen.game.run.creatures;

import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorStateMachine;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Actor;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.*;

/** Orchestrates Walker B's patrol and bite charge. */
final class WalkerBBrain implements CreatureBrain {
    private final WaitState warning = new WaitState(CreatureAction.BITE_WARNING, WALKER_BITE_WARNING_SECONDS);
    private final WaitState recovery = new WaitState(CreatureAction.RECOVER, WALKER_CHARGE_RECOVERY_SECONDS);
    private final PatrolState patrol = new PatrolState(WALKER_MOVE_MIN_SECONDS, WALKER_MOVE_MAX_SECONDS,
            WALKER_OBSERVE_SIDE_SECONDS);
    private final ChargeState charge = new ChargeState(WALKER_RUN_SPEED_FACTOR, WALKER_BITE_CHARGE_SECONDS, true);

    @Override public void init(Actor actor, ActorStateMachine<Actor, CreatureAction> states) {
        states.register(patrol.key(), patrol);
        states.register(charge.key(), charge);
        states.register(warning.key(), warning);
        states.register(recovery.key(), recovery);
        states.onEnd(warning.key(), charge.key());
        states.onEnd(charge.key(), recovery.key());
        states.onEnd(recovery.key(), patrol.key());
        actor.addComponent(new WalkerFamilyComponent(states, warning.key(),
                WALKER_B_ALARM_TOWARD_PLAYER_CHANCE, null));
    }

    @Override public boolean onHit(Actor actor, ActorStateMachine<Actor, CreatureAction> states,
                                   Actor source) {
        return states.is(warning.key()) || states.is(charge.key()) || states.is(recovery.key())
                || warn(actor, states, source);
    }

    @Override public void onWear(Actor actor, ActorStateMachine<Actor, CreatureAction> states,
                                 Actor source, float remaining) {
        warn(actor, states, source);
    }

    private boolean warn(Actor actor, ActorStateMachine<Actor, CreatureAction> states,
                           Actor source) {
        if (source == null || !states.is(patrol.key())) return false;
        if (!states.transitionTo(warning.key(), actor)) return false;
        warning.faceSource(actor, source);
        return true;
    }
}
