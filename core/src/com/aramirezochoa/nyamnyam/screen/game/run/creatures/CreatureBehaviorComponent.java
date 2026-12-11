package com.aramirezochoa.nyamnyam.screen.game.run.creatures;

import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Actor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.ActorComponent;

/** Shared runtime API for a creature's composed behavior strategy. */
public final class CreatureBehaviorComponent implements ActorComponent {
    private final CreatureStrategy strategy;

    public CreatureBehaviorComponent(CreatureStrategy strategy) {
        if (strategy == null) throw new IllegalArgumentException("Creature strategy is required");
        this.strategy = strategy;
    }

    @Override public void update(float deltaTime, Actor actor) {
        strategy.update(deltaTime, actor);
    }

    public void resetBehavior(Actor actor) {
        strategy.resetBehavior(actor);
    }

    public CreatureAction currentAction() { return strategy.currentAction(); }

    public void onBurstReleased(Actor actor) {
        strategy.onBurstReleased(actor);
    }

    public void angry(Actor actor) {
        strategy.angry(actor);
    }
}
