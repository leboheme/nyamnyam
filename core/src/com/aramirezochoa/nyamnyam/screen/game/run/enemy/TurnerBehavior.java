package com.aramirezochoa.nyamnyam.screen.game.run.enemy;

/** Walks like the basic walker, but turns before stepping off its platform. */
public class TurnerBehavior extends WalkerBehavior {
    @Override
    protected boolean shouldTurnAtEdge(float step) {
        return !EnemyPerception.hasGroundAhead(getEnemy(), step);
    }
}
