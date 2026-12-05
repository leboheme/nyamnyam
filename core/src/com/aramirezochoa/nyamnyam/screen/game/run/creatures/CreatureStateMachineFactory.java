package com.aramirezochoa.nyamnyam.screen.game.run.creatures;

import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorController;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorStateMachine;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeActor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeCombatComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeComponent;

import java.util.function.Consumer;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.CREATURE_HURT_SECONDS;

/** Adds the standard damage reactions to a creature's single state machine. */
final class CreatureStateMachineFactory {
    private CreatureStateMachineFactory() { }

    static ActorStateMachine<RuntimeActor, CreatureAction> create(
            RuntimeActor actor, CreatureAction initial, CreatureAction afterHurt,
            Consumer<ActorStateMachine<RuntimeActor, CreatureAction>> configure,
            ActorController<RuntimeActor> controller) {
        ActorStateMachine<RuntimeActor, CreatureAction> states = new ActorStateMachine<>();
        configure.accept(states);
        states.register(CreatureAction.HURT, new CreatureReactionState(CreatureAction.HURT, CREATURE_HURT_SECONDS));
        states.register(CreatureAction.DEFEATED, new CreatureReactionState(CreatureAction.DEFEATED, 0));
        states.onEnd(CreatureAction.HURT, afterHurt == null ? initial : afterHurt);
        states.start(initial, actor);

        RuntimeCombatComponent health = actor.getComponent(RuntimeCombatComponent.class);
        health.setReactions(() -> states.restart(CreatureAction.HURT, actor),
                () -> states.transitionTo(CreatureAction.DEFEATED, actor));
        actor.addComponent(new RuntimeComponent() {
            @Override public void update(float deltaTime, RuntimeActor owner) {
                if (states.is(CreatureAction.HURT)) states.update(owner, deltaTime);
                else if (!states.is(CreatureAction.DEFEATED)) controller.update(deltaTime);
            }
        });
        return states;
    }
}
