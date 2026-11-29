package com.aramirezochoa.nyamnyam.screen.game.run.enemy;

import com.aramirezochoa.nyamnyam.screen.game.core.entity.state.EntityState;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.state.EntityStateFactory;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.BIG_WALKER_SPEED;

/** Larger, slower walker; shares the small walker's decisions and full-body hitbox. */
public class BigWalkerEnemy extends WalkerEnemy {
    @Override
    protected EntityState getInitialState() {
        BigWalkerBehavior behavior = EntityStateFactory.state(BigWalkerBehavior.class);
        behavior.setAvatar(this);
        return behavior;
    }

    @Override
    protected float getWalkVelocity() { return BIG_WALKER_SPEED; }
}
