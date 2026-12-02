package com.aramirezochoa.nyamnyam.screen.game.run.actor;

import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.ObjectMap;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.avatar.types.DirectionType;

/**
 * Small state-machine coordinator shared by controllable and autonomous actors.
 * The controller decides when to request a transition; states own their local lifecycle.
 */
public final class ActorStateMachine<C, S> {
    private final ObjectMap<S, ActorBehaviorState<C, S>> registered = new ObjectMap<S, ActorBehaviorState<C, S>>();
    private final ObjectMap<S, S> endTransitions = new ObjectMap<S, S>();
    private final ObjectMap<S, Array<ActorStateExitListener<C>>> exitListeners =
            new ObjectMap<S, Array<ActorStateExitListener<C>>>();
    private ActorBehaviorState<C, S> current;

    public void register(S key, ActorBehaviorState<C, S> state) {
        if (!key.equals(state.key())) {
            throw new IllegalArgumentException("State key does not match registration: " + key);
        }
        if (registered.containsKey(key)) {
            throw new IllegalArgumentException("State already registered: " + key);
        }
        registered.put(key, state);
    }

    public void onEnd(S from, S to) {
        requireRegistered(to);
        endTransitions.put(from, to);
    }

    public void onExit(S key, ActorStateExitListener<C> listener) {
        Array<ActorStateExitListener<C>> listeners = exitListeners.get(key);
        if (listeners == null) {
            listeners = new Array<ActorStateExitListener<C>>(false, 2);
            exitListeners.put(key, listeners);
        }
        listeners.add(listener);
    }

    public void start(S key, C context) {
        current = requireRegistered(key);
        current.enter(context);
    }

    public boolean transitionTo(S key, C context) {
        ActorBehaviorState<C, S> next = requireRegistered(key);
        if (current == next) return false;
        if (current != null && !current.canBeInterruptedBy(next.priority())) return false;
        leaveCurrent(context);
        current = next;
        current.enter(context);
        return true;
    }

    public boolean restart(S key, C context) {
        ActorBehaviorState<C, S> state = requireRegistered(key);
        if (current != state) return transitionTo(key, context);
        leaveCurrent(context);
        current.enter(context);
        return true;
    }

    public ActorStateSignal update(C context, float deltaTime) {
        ActorStateSignal signal = current.update(deltaTime);
        if (signal == ActorStateSignal.COMPLETE) {
            S next = endTransitions.get(current.key());
            if (next != null) {
                transitionTo(next, context);
                return ActorStateSignal.NONE;
            }
        }
        return signal;
    }

    public S currentKey() { return current == null ? null : current.key(); }
    public boolean is(S key) {
        S currentKey = currentKey();
        return currentKey != null && currentKey.equals(key);
    }
    public DirectionType facingOverride(C context) {
        return current == null ? null : current.facingOverride(context);
    }
    public int movementSign() { return current == null ? 0 : current.movementSign(); }
    public boolean consumeTurnRequest() { return current != null && current.consumeTurnRequest(); }

    private ActorBehaviorState<C, S> requireRegistered(S key) {
        ActorBehaviorState<C, S> state = registered.get(key);
        if (state == null) throw new IllegalStateException("No state registered for key: " + key);
        return state;
    }

    private void leaveCurrent(C context) {
        S key = current.key();
        current.exit();
        Array<ActorStateExitListener<C>> listeners = exitListeners.get(key);
        if (listeners != null) {
            for (ActorStateExitListener<C> listener : listeners) listener.onExit(context);
        }
    }
}
