package com.aramirezochoa.nyamnyam.screen.game.run.enemy;

import com.aramirezochoa.nyamnyam.screen.game.core.entity.avatar.enemy.Enemy;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.avatar.types.DirectionType;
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

    /** Caller owns the renderer's projection and begin/end lifecycle. */
    public void renderVisionDebug(ShapeRenderer renderer) {
        Rectangle body = getCollisionBounds();
        float x = body.x + body.width / 2, y = body.y + body.height * 0.75f;
        float farX = x + (getLookingAt() == DirectionType.RIGHT ? 1 : -1) * ChaserBehavior.VISION.range;
        float extent = ChaserBehavior.VISION.range * ChaserBehavior.VISION.slope;
        ChaserBehavior behavior = currentState instanceof ChaserBehavior ? (ChaserBehavior) currentState : null;
        boolean remembers = behavior != null && behavior.hasRememberedTarget();
        if (remembers) renderer.setColor(0.2f, 1f, 0.3f, 0.65f);
        else renderer.setColor(0.75f, 0.4f, 1f, 0.65f);
        renderer.line(x, y, farX, y + extent);
        renderer.line(x, y, farX, y - extent);
        renderer.line(farX, y - extent, farX, y + extent);
        if (remembers) {
            float tx = behavior.getLastSeenX(), ty = behavior.getLastSeenY();
            renderer.line(tx - 4, ty, tx + 4, ty);
            renderer.line(tx, ty - 4, tx, ty + 4);
        }
    }
}
