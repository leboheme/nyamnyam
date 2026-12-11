package com.aramirezochoa.nyamnyam.screen.game.run.creatures;

import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeActor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeComponent;

/** Shared runtime API for a creature's composed behavior strategy. */
public final class CreatureBehaviorComponent implements RuntimeComponent {
    private final CreatureStrategy strategy;

    public CreatureBehaviorComponent(CreatureStrategy strategy) {
        if (strategy == null) throw new IllegalArgumentException("Creature strategy is required");
        this.strategy = strategy;
    }

    @Override public void update(float deltaTime, RuntimeActor actor) {
        strategy.update(deltaTime, actor);
    }

    public void resetBehavior(RuntimeActor actor) {
        strategy.resetBehavior(actor);
    }

    public CreatureAction currentAction() { return strategy.currentAction(); }

    public void onBurstReleased(RuntimeActor actor) {
        strategy.onBurstReleased(actor);
    }

    public void angry(RuntimeActor actor) {
        strategy.angry(actor);
    }
}
