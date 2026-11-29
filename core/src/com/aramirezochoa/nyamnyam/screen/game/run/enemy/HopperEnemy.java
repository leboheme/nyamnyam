package com.aramirezochoa.nyamnyam.screen.game.run.enemy;

import com.aramirezochoa.nyamnyam.screen.game.core.entity.avatar.enemy.Enemy;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.state.EntityState;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.state.EntityStateFactory;

/** Provisional 32-pixel enemy with a solid-color placeholder. */
public class HopperEnemy extends Enemy {
    @Override
    protected EntityState getInitialState() {
        HopperBehavior behavior = EntityStateFactory.state(HopperBehavior.class);
        behavior.setAvatar(this);
        return behavior;
    }

    @Override
    protected float getBoxOffset() { return 0; }
}
