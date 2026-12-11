package com.aramirezochoa.nyamnyam.screen.game.run.creatures;

import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorBehaviorState;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorStateSignal;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Actor;
import com.badlogic.gdx.math.MathUtils;

import java.util.function.Consumer;

/** Gives a brain one decision during a stationary pause. */
final class ThinkState implements ActorBehaviorState<Actor, CreatureAction> {
    private final Consumer<Actor> decide;
    private float remaining;

    ThinkState(Consumer<Actor> decide) {
        this.decide = decide;
    }

    @Override public CreatureAction key() { return CreatureAction.THINK; }

    @Override public void enter(Actor actor) {
        actor.getIntentComponent().getIntent().horizontal = 0;
        remaining = MathUtils.random(0.5f, 1f);
        decide.accept(actor);
    }

    @Override public ActorStateSignal update(float deltaTime) {
        remaining -= deltaTime;
        return remaining <= 0 ? ActorStateSignal.COMPLETE : ActorStateSignal.NONE;
    }

    @Override public int movementSign() { return 0; }
}
