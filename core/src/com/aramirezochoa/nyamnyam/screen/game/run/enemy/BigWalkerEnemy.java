package com.aramirezochoa.nyamnyam.screen.game.run.enemy;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.BIG_WALKER_SPEED;

/** Larger, slower walker; shares the small walker's decisions and full-body hitbox. */
public class BigWalkerEnemy extends WalkerEnemy {
    @Override
    protected float getWalkVelocity() { return BIG_WALKER_SPEED; }
}
