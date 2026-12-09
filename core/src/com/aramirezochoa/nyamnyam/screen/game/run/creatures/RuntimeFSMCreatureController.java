package com.aramirezochoa.nyamnyam.screen.game.run.creatures;

import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorStateMachine;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeActor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeCombatComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeWearReceiver;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.CREATURE_HURT_SECONDS;

/** Owns a creature’s state machine and runs its brain alongside common combat reactions. */
public final class RuntimeFSMCreatureController implements RuntimeComponent {
    private final ActorStateMachine<RuntimeActor, CreatureAction> states = new ActorStateMachine<>();
    private final CreatureAction defaultAction;
    private final CreatureBrain brain;

    RuntimeFSMCreatureController(RuntimeActor actor, CreatureAction defaultAction, CreatureAction afterHurt,
                                 CreatureAction afterStun, CreatureBrain brain) {
        this.defaultAction = defaultAction;
        this.brain = brain;
        states.register(CreatureAction.HURT, new CreatureReactionState(CreatureAction.HURT, CREATURE_HURT_SECONDS));
        states.register(CreatureAction.DEFEATED, new CreatureReactionState(CreatureAction.DEFEATED, 0));
        CreatureAction recover = afterHurt == null ? defaultAction : afterHurt;
        CreatureReactionState stunned = new CreatureReactionState(CreatureAction.STUNNED, 0);
        states.register(CreatureAction.STUNNED, stunned);
        states.register(CreatureAction.CAPTURED, new CreatureReactionState(CreatureAction.CAPTURED, 0));
        brain.init(actor, states);
        states.onEnd(CreatureAction.HURT, recover);
        states.onEnd(CreatureAction.STUNNED, afterStun == null ? recover : afterStun);
        states.start(defaultAction, actor);

        RuntimeCombatComponent health = actor.getComponent(RuntimeCombatComponent.class);
        health.setStunReaction(seconds -> {
            if (!states.transitionTo(CreatureAction.STUNNED, actor)) return false;
            stunned.setRemaining((float) seconds);
            return true;
        }, () -> states.is(CreatureAction.STUNNED));
        health.setReactions(() -> {
            if (!brain.onHit(actor, states, health.getLastAttacker())) states.restart(CreatureAction.HURT, actor);
        }, () -> states.transitionTo(CreatureAction.DEFEATED, actor));
        RuntimeWearReceiver wear = actor.getComponent(RuntimeWearReceiver.class);
        if (wear != null) wear.onWear((source, remaining) -> brain.onWear(actor, states, source, remaining));
        health.onDisturbed(source -> {
            if (actor.getMotion().grounded) brain.onDisturbed(actor, states, source);
        });
    }

    @Override public void update(float deltaTime, RuntimeActor owner) {
        switch (states.currentKey()) {
            case HURT, STUNNED -> states.update(owner, deltaTime);
            case CAPTURED, DEFEATED -> { }
            default -> brain.update(owner, states, deltaTime);
        }
    }

    /** Cancels the current action after a successful capture. */
    public void onCaptured(RuntimeActor actor) {
        states.transitionTo(CreatureAction.CAPTURED, actor);
    }

    /** Restarts the creature's normal behavior when it leaves a bubble alive. */
    public void onReleased(RuntimeActor actor) {
        if (is(CreatureAction.CAPTURED)) states.transitionTo(defaultAction, actor);
    }

    /** Stops creature attacks during a nonlethal release from a burst bubble. */
    public void onBurstReleased(RuntimeActor actor) {
        states.restart(CreatureAction.HURT, actor);
    }

    CreatureAction currentKey() { return states.currentKey(); }

    boolean is(CreatureAction action) { return states.is(action); }
}
