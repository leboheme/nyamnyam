package com.aramirezochoa.nyamnyam.screen.game.run.creatures;

import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorStateMachine;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Actor;

/** Leads the room swarm or continuously orbits its leader. */
final class MosquitoBrain implements CreatureBrain {
    private final AirOrbitState flight;

    MosquitoBrain(RedFlySwarm swarm) {
        flight = new AirOrbitState(swarm);
    }

    @Override public void init(Actor actor, ActorStateMachine<Actor, CreatureAction> states) {
        states.register(flight.key(), flight);
    }
}
