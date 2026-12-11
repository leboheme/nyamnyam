package com.aramirezochoa.nyamnyam.screen.game.run.creatures;

import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorStateMachine;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Actor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.CombatComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.WearReceiver;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.CREATURE_ANGER_SECONDS;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.CREATURE_HURT_SECONDS;

/** FSM-backed creature strategy with shared combat reactions. */
public final class FSMCreature implements CreatureStrategy {
    private final ActorStateMachine<Actor, CreatureAction> states = new ActorStateMachine<>();
    private final CreatureAction defaultAction;
    private final CreatureBrain brain;

    FSMCreature(Actor actor, CreatureAction defaultAction, CreatureAction afterHurt, CreatureBrain brain) {
        this.defaultAction = defaultAction;
        this.brain = brain;
        states.register(CreatureAction.HURT, new CreatureReactionState(CreatureAction.HURT, CREATURE_HURT_SECONDS));
        states.register(CreatureAction.DEFEATED, new CreatureReactionState(CreatureAction.DEFEATED, 0));
        CreatureAction recover = afterHurt == null ? defaultAction : afterHurt;
        brain.init(actor, states);
        states.onEnd(CreatureAction.HURT, recover);
        states.start(defaultAction, actor);

        CombatComponent health = actor.getComponent(CombatComponent.class);
        health.setReactions(() -> {
            if (!brain.onHit(actor, states, health.getLastAttacker())) states.restart(CreatureAction.HURT, actor);
        }, () -> states.transitionTo(CreatureAction.DEFEATED, actor));
        WearReceiver wear = actor.getComponent(WearReceiver.class);
        if (wear != null) wear.onWear((source, remaining) -> brain.onWear(actor, states, source, remaining));
    }

    @Override public void update(float deltaTime, Actor owner) {
        switch (states.currentKey()) {
            case HURT -> states.update(owner, deltaTime);
            case DEFEATED -> { }
            default -> brain.update(owner, states, deltaTime);
        }
    }

    /** Stops creature attacks during a nonlethal release from a burst bubble. */
    @Override public void onBurstReleased(Actor actor) {
        states.restart(CreatureAction.HURT, actor);
    }

    @Override public void resetBehavior(Actor actor) {
        if (!states.is(defaultAction)) states.transitionTo(defaultAction, actor);
    }

    @Override public CreatureAction currentAction() { return states.currentKey(); }

    @Override public void angry(Actor actor) {
        CreatureComponent creature = actor.getComponent(CreatureComponent.class);
        if (creature != null) creature.setMood(CreatureComponent.Mood.ANGRY, CREATURE_ANGER_SECONDS);
    }
}
