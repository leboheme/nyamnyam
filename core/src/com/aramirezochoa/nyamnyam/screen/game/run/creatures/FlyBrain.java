package com.aramirezochoa.nyamnyam.screen.game.run.creatures;

import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorStateMachine;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Actor;

/** Black flies hover and avoid neighbors; green flies continuously follow the player. */
final class FlyBrain implements CreatureBrain {
    private final boolean pursues;

    FlyBrain(boolean pursues) { this.pursues = pursues; }

    @Override public void init(Actor actor, ActorStateMachine<Actor, CreatureAction> states) {
        if (pursues) {
            AirPursuitState flight = new AirPursuitState();
            states.register(flight.key(), flight);
        } else {
            AirHoverState hover = new AirHoverState();
            states.register(hover.key(), hover);
        }
    }
}
