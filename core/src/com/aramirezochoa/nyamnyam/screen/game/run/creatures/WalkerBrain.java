package com.aramirezochoa.nyamnyam.screen.game.run.creatures;

import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorStateMachine;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Actor;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.*;

/**
 * Orchestrates Walker's patrol and panic reaction.
 */
final class WalkerBrain implements CreatureBrain {
    private final PatrolState patrol = new PatrolState(WALKER_MOVE_MIN_SECONDS, WALKER_MOVE_MAX_SECONDS,
            WALKER_OBSERVE_SIDE_SECONDS);
    private final PanicState panic = new PanicState(WALKER_PANIC_SECONDS, WALKER_RUN_SPEED_FACTOR);

    @Override
    public void init(Actor actor, ActorStateMachine<Actor, CreatureAction> states) {
        states.register(patrol.key(), patrol);
        states.register(panic.key(), panic);
        states.onEnd(panic.key(), patrol.key());
        actor.addComponent(new WalkerFamilyComponent(states, panic.key(),
                WALKER_ALARM_TOWARD_PLAYER_CHANCE, null));
    }

    @Override
    public boolean onHit(Actor actor, ActorStateMachine<Actor, CreatureAction> states,
                         Actor source) {
        return states.is(panic.key()) || flee(actor, states, source);
    }

    @Override
    public void onWear(Actor actor, ActorStateMachine<Actor, CreatureAction> states,
                       Actor source, float remaining) {
        flee(actor, states, source);
    }

    private boolean flee(Actor actor, ActorStateMachine<Actor, CreatureAction> states,
                         Actor source) {
        if (source == null || !states.is(patrol.key())) return false;
        if (!states.transitionTo(panic.key(), actor)) return false;
        panic.fleeFrom(actor, source);
        return true;
    }
}
