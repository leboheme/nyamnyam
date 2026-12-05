package com.aramirezochoa.nyamnyam.screen.game.run.creatures;

import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorController;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorStateMachine;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeActor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeCombatComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeWearComponent;

import java.util.function.Consumer;
import java.util.function.Predicate;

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
        CreatureAction recover = afterHurt == null ? initial : afterHurt;
        states.onEnd(CreatureAction.HURT, recover);
        RuntimeWearComponent wear = actor.getComponent(RuntimeWearComponent.class);
        if (wear != null) {
            states.register(CreatureAction.STUNNED,
                    new CreatureReactionState(CreatureAction.STUNNED, wear.getStunSeconds()));
            states.onEnd(CreatureAction.STUNNED, recover);
            states.onExit(CreatureAction.STUNNED, owner -> wear.reset());
            wear.onStun(() -> states.transitionTo(CreatureAction.STUNNED, actor));
        }
        states.start(initial, actor);

        RuntimeCombatComponent health = actor.getComponent(RuntimeCombatComponent.class);
        health.setReactions(() -> states.restart(CreatureAction.HURT, actor),
                () -> states.transitionTo(CreatureAction.DEFEATED, actor));
        actor.addComponent(new RuntimeComponent() {
            @Override public void update(float deltaTime, RuntimeActor owner) {
                if (states.is(CreatureAction.HURT) || states.is(CreatureAction.STUNNED)) states.update(owner, deltaTime);
                else if (!states.is(CreatureAction.DEFEATED)) controller.update(deltaTime);
            }
        });
        return states;
    }

    /** Routes a disturbance to a configured state when the creature can react. */
    static void onDisturbed(RuntimeActor actor, ActorStateMachine<RuntimeActor, CreatureAction> states,
                            CreatureAction destination, Predicate<CreatureAction> canReact,
                            Consumer<RuntimeActor> prepare) {
        actor.getComponent(RuntimeCombatComponent.class).onDisturbed(source -> {
            if (!actor.getMotion().grounded || !canReact.test(states.currentKey())) return;
            if (states.is(destination) || states.transitionTo(destination, actor)) prepare.accept(source);
        });
    }
}
