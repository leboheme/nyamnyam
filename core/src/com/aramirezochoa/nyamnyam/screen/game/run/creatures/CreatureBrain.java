package com.aramirezochoa.nyamnyam.screen.game.run.creatures;

import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorStateMachine;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Actor;

/** Species behavior operating on the state machine supplied by its creature controller. */
interface CreatureBrain {
    void init(Actor actor, ActorStateMachine<Actor, CreatureAction> states);

    default void update(Actor actor, ActorStateMachine<Actor, CreatureAction> states, float deltaTime) {
        states.update(actor, deltaTime);
    }

    /** Returns whether the brain handled the hit itself. */
    default boolean onHit(Actor actor, ActorStateMachine<Actor, CreatureAction> states,
                          Actor source) {
        return false;
    }

    default void onWear(Actor actor, ActorStateMachine<Actor, CreatureAction> states,
                        Actor source, float remaining) { }
}
