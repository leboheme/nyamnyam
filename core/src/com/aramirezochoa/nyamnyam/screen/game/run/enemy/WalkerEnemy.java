package com.aramirezochoa.nyamnyam.screen.game.run.enemy;

import com.aramirezochoa.nyamnyam.screen.game.core.entity.avatar.enemy.Enemy;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.state.EntityState;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.state.EntityStateFactory;

/** Provisional 16-pixel enemy with a solid-color placeholder. */
public class WalkerEnemy extends Enemy {
    @Override
    protected EntityState getInitialState() {
        WalkerBehavior behavior = EntityStateFactory.state(WalkerBehavior.class);
        behavior.setAvatar(this);
        return behavior;
    }

    @Override
    protected float getBoxOffset() { return 0; }
}
