package com.aramirezochoa.nyamnyam.screen.game.run.creatures;

import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeActor;

/** Supplies a creature's behavior behind the shared creature behavior component. */
public interface CreatureStrategy {
    void update(float deltaTime, RuntimeActor actor);

    /** Leaves the current behavior cleanly and returns to the strategy's initial behavior. */
    void resetBehavior(RuntimeActor actor);

    /** Action exposed to presentation systems when the strategy has one. */
    CreatureAction currentAction();

    /** Stops attacks after a creature survives a burst bubble. */
    void onBurstReleased(RuntimeActor actor);

    /** Creature gets angry temporary */
    void angry(RuntimeActor actor);
}
