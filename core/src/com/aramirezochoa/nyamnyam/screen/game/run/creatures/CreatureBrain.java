package com.aramirezochoa.nyamnyam.screen.game.run.creatures;

import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorStateMachine;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeActor;

/** Species behavior operating on the state machine supplied by its creature controller. */
interface CreatureBrain {
    void init(RuntimeActor actor, ActorStateMachine<RuntimeActor, CreatureAction> states);

    default void update(RuntimeActor actor, ActorStateMachine<RuntimeActor, CreatureAction> states, float deltaTime) {
        states.update(actor, deltaTime);
    }

    /** Returns whether the brain handled the hit itself. */
    default boolean onHit(RuntimeActor actor, ActorStateMachine<RuntimeActor, CreatureAction> states,
                          RuntimeActor source) {
        return false;
    }

    default void onWear(RuntimeActor actor, ActorStateMachine<RuntimeActor, CreatureAction> states,
                        RuntimeActor source, float remaining) { }

    default void onDisturbed(RuntimeActor actor, ActorStateMachine<RuntimeActor, CreatureAction> states,
                             RuntimeActor source) { }
}
