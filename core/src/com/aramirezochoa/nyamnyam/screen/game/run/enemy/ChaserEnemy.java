package com.aramirezochoa.nyamnyam.screen.game.run.enemy;

import com.aramirezochoa.nyamnyam.screen.game.core.entity.avatar.enemy.Enemy;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.state.EntityState;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.state.EntityStateFactory;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Rectangle;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.CHASER_SPEED;

/** Provisional 32-pixel chaser. F10 shows its potential field, before terrain occlusion. */
public class ChaserEnemy extends Enemy {
    @Override
    protected EntityState getInitialState() {
        ChaserBehavior behavior = EntityStateFactory.state(ChaserBehavior.class);
        behavior.setAvatar(this);
        return behavior;
    }

    @Override protected float getBoxOffset() { return 0; }
    @Override protected float getWalkVelocity() { return CHASER_SPEED; }
    /** Chaser-specific memory marker; the shared renderer owns its vision field. */
    public void renderMemoryDebug(ShapeRenderer renderer) {
        ChaserBehavior behavior = currentState instanceof ChaserBehavior ? (ChaserBehavior) currentState : null;
        boolean remembers = behavior != null && behavior.hasRememberedTarget();
        if (remembers) {
            renderer.setColor(0.2f, 1f, 0.3f, 0.65f);
            float tx = behavior.getLastSeenX(), ty = behavior.getLastSeenY();
            renderer.line(tx - 4, ty, tx + 4, ty);
            renderer.line(tx, ty - 4, tx, ty + 4);
        }
    }
}
