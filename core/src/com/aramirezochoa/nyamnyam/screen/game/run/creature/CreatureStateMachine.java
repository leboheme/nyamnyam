package com.aramirezochoa.nyamnyam.screen.game.run.creature;

import com.aramirezochoa.nyamnyam.screen.game.core.entity.avatar.types.DirectionType;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.ObjectMap;

/** Small hierarchical-state-machine coordinator shared by creature behaviors. */
final class CreatureStateMachine {
    private final ObjectMap<CreatureAction, CreatureBehaviorState> registered = new ObjectMap<CreatureAction, CreatureBehaviorState>();
    private final ObjectMap<CreatureAction, CreatureAction> endTransitions = new ObjectMap<CreatureAction, CreatureAction>();
    private final ObjectMap<CreatureAction, Array<CreatureStateExitListener>> exitListeners =
            new ObjectMap<CreatureAction, Array<CreatureStateExitListener>>();
    private CreatureBehaviorState current;

    void register(CreatureAction action, CreatureBehaviorState state) {
        if (state.action() != action) {
            throw new IllegalArgumentException("State action does not match registration: " + action);
        }
        if (registered.containsKey(action)) {
            throw new IllegalArgumentException("State already registered: " + action);
        }
        registered.put(action, state);
    }

    void onEnd(CreatureAction from, CreatureAction to) {
        requireRegistered(to);
        endTransitions.put(from, to);
    }

    void onExit(CreatureAction action, CreatureStateExitListener listener) {
        Array<CreatureStateExitListener> listeners = exitListeners.get(action);
        if (listeners == null) {
            listeners = new Array<CreatureStateExitListener>(false, 2);
            exitListeners.put(action, listeners);
        }
        listeners.add(listener);
    }

    void start(CreatureAction action, Creature creature) {
        current = requireRegistered(action);
        current.enter(creature);
    }

    boolean transitionTo(CreatureAction action, Creature creature) {
        CreatureBehaviorState next = requireRegistered(action);
        if (current == next) return false;
        if (current != null && !current.canBeInterruptedBy(next.priority())) return false;
        leaveCurrent(creature);
        current = next;
        current.enter(creature);
        return true;
    }

    boolean restart(CreatureAction action, Creature creature) {
        CreatureBehaviorState state = requireRegistered(action);
        if (current != state) return transitionTo(action, creature);
        leaveCurrent(creature);
        current.enter(creature);
        return true;
    }

    CreatureStateSignal update(Creature creature, float deltaTime) {
        CreatureStateSignal signal = current.update(deltaTime);
        if (signal == CreatureStateSignal.COMPLETE) {
            CreatureAction next = endTransitions.get(current.action());
            if (next != null) {
                transitionTo(next, creature);
                return CreatureStateSignal.NONE;
            }
        }
        return signal;
    }
    CreatureAction currentAction() { return current == null ? null : current.action(); }
    boolean is(CreatureAction action) { return currentAction() == action; }
    DirectionType facingOverride(Creature creature) {
        return current == null ? null : current.facingOverride(creature);
    }
    CreatureAction action() { return current == null ? CreatureAction.REST : current.action(); }
    int movementSign() { return current == null ? 0 : current.movementSign(); }
    boolean consumeTurnRequest() { return current != null && current.consumeTurnRequest(); }

    private CreatureBehaviorState requireRegistered(CreatureAction action) {
        CreatureBehaviorState state = registered.get(action);
        if (state == null) throw new IllegalStateException("No state registered for action: " + action);
        return state;
    }

    private void leaveCurrent(Creature creature) {
        CreatureAction action = current.action();
        current.exit();
        Array<CreatureStateExitListener> listeners = exitListeners.get(action);
        if (listeners != null) {
            for (CreatureStateExitListener listener : listeners) listener.onExit(creature);
        }
    }

}
