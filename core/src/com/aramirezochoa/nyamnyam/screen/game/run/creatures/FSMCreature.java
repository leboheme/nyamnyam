package com.aramirezochoa.nyamnyam.screen.game.run.creatures;

import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorStateMachine;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeActor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeCombatComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeWearReceiver;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.CREATURE_HURT_SECONDS;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.CREATURE_ANGER_SECONDS;

/** FSM-backed creature strategy with shared combat reactions. */
public final class FSMCreature implements CreatureStrategy {
    private final ActorStateMachine<RuntimeActor, CreatureAction> states = new ActorStateMachine<>();
    private final CreatureAction defaultAction;
    private final CreatureBrain brain;

    FSMCreature(RuntimeActor actor, CreatureAction defaultAction, CreatureAction afterHurt, CreatureBrain brain) {
        this.defaultAction = defaultAction;
        this.brain = brain;
        states.register(CreatureAction.HURT, new CreatureReactionState(CreatureAction.HURT, CREATURE_HURT_SECONDS));
        states.register(CreatureAction.DEFEATED, new CreatureReactionState(CreatureAction.DEFEATED, 0));
        CreatureAction recover = afterHurt == null ? defaultAction : afterHurt;
        brain.init(actor, states);
        states.onEnd(CreatureAction.HURT, recover);
        states.start(defaultAction, actor);

        RuntimeCombatComponent health = actor.getComponent(RuntimeCombatComponent.class);
        health.setReactions(() -> {
            if (!brain.onHit(actor, states, health.getLastAttacker())) states.restart(CreatureAction.HURT, actor);
        }, () -> states.transitionTo(CreatureAction.DEFEATED, actor));
        RuntimeWearReceiver wear = actor.getComponent(RuntimeWearReceiver.class);
        if (wear != null) wear.onWear((source, remaining) -> brain.onWear(actor, states, source, remaining));
    }

    @Override public void update(float deltaTime, RuntimeActor owner) {
        switch (states.currentKey()) {
            case HURT -> states.update(owner, deltaTime);
            case DEFEATED -> { }
            default -> brain.update(owner, states, deltaTime);
        }
    }

    /** Stops creature attacks during a nonlethal release from a burst bubble. */
    @Override public void onBurstReleased(RuntimeActor actor) {
        states.restart(CreatureAction.HURT, actor);
    }

    @Override public void resetBehavior(RuntimeActor actor) {
        if (!states.is(defaultAction)) states.transitionTo(defaultAction, actor);
    }

    @Override public CreatureAction currentAction() { return states.currentKey(); }

    @Override public void angry(RuntimeActor actor) {
        RuntimeCreatureComponent creature = actor.getComponent(RuntimeCreatureComponent.class);
        if (creature != null) creature.setMood(RuntimeCreatureComponent.Mood.ANGRY, CREATURE_ANGER_SECONDS);
    }
}
