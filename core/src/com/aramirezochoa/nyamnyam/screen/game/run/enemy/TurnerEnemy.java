package com.aramirezochoa.nyamnyam.screen.game.run.enemy;

import com.aramirezochoa.nyamnyam.screen.game.core.entity.avatar.enemy.Enemy;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.state.EntityState;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.state.EntityStateFactory;

/** Provisional 16-pixel enemy with a solid-color placeholder. */
public class TurnerEnemy extends Enemy {
    @Override
    protected EntityState getInitialState() {
        TurnerBehavior behavior = EntityStateFactory.state(TurnerBehavior.class);
        behavior.setAvatar(this);
        return behavior;
    }

    @Override
    protected float getBoxOffset() { return 0; }
}
