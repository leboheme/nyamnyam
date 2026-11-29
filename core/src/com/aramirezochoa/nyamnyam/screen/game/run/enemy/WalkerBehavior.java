package com.aramirezochoa.nyamnyam.screen.game.run.enemy;

import com.aramirezochoa.nyamnyam.screen.game.core.entity.avatar.GameWrapperAssistant;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.avatar.types.DirectionType;

/** Walks and turns at walls, optionally avoiding platform edges. */
public class WalkerBehavior extends EnemyBehavior {

    private boolean wallContact;

    protected boolean shouldTurnAtEdge(float step) {
        return false;
    }

    @Override
    public boolean update(float deltaTime) {
        wallContact = false;
        float speed = getEnemy().getVelocity();
        float step = (avatar.getLookingAt() == DirectionType.RIGHT ? speed : -speed) * deltaTime;
        if (avatar.grounded && !avatar.isInPortalTransit() && shouldTurnAtEdge(step)) {
            avatar.setLookingAt(avatar.getLookingAt().flip());
        }
        avatar.setMovementX(avatar.getLookingAt() == DirectionType.RIGHT ? speed : -speed);
        GameWrapperAssistant.updateEntity(avatar, deltaTime, false);
        if (wallContact) avatar.setLookingAt(avatar.getLookingAt().flip());
        return false;
    }

    @Override
    public void onWallContact() {
        wallContact = true;
    }

    @Override
    public void reset() {
        wallContact = false;
        avatar = null;
    }
}
