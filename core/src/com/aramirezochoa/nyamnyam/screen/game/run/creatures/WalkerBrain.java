package com.aramirezochoa.nyamnyam.screen.game.run.creatures;

import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorStateMachine;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeActor;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.*;

/**
 * Orchestrates Walker's patrol and panic reaction.
 */
final class WalkerBrain implements CreatureBrain {
    private final PatrolState patrol = new PatrolState(WALKER_MOVE_MIN_SECONDS, WALKER_MOVE_MAX_SECONDS,
            WALKER_OBSERVE_SIDE_SECONDS);
    private final PanicState panic = new PanicState(WALKER_PANIC_SECONDS, WALKER_RUN_SPEED_FACTOR);

    @Override
    public void init(RuntimeActor actor, ActorStateMachine<RuntimeActor, CreatureAction> states) {
        states.register(patrol.key(), patrol);
        states.register(panic.key(), panic);
        states.onEnd(panic.key(), patrol.key());
    }

    @Override
    public boolean onHit(RuntimeActor actor, ActorStateMachine<RuntimeActor, CreatureAction> states,
                         RuntimeActor source) {
        return states.is(panic.key()) || flee(actor, states, source);
    }

    @Override
    public void onWear(RuntimeActor actor, ActorStateMachine<RuntimeActor, CreatureAction> states,
                       RuntimeActor source, float remaining) {
        flee(actor, states, source);
    }

    private boolean flee(RuntimeActor actor, ActorStateMachine<RuntimeActor, CreatureAction> states,
                         RuntimeActor source) {
        if (source == null || !states.is(patrol.key())) return false;
        panic.fleeFrom(source);
        return states.transitionTo(panic.key(), actor);
    }
}
