package com.aramirezochoa.nyamnyam.screen.game.run.enemy;

import com.aramirezochoa.nyamnyam.screen.game.core.TerrainQueries;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.avatar.GameWrapperAssistant;

/** Walks like the basic walker, but turns before stepping off its platform. */
public class TurnerBehavior extends WalkerBehavior {
    @Override
    protected void onRestFinished() {
        avatar.setLookingAt(avatar.getLookingAt().flip());
    }

    @Override
    protected boolean shouldTurnAtEdge(float step) {
        return !TerrainQueries.hasGroundAhead(avatar.getParent().getCollisionWorld(), avatar.getCollisionBounds(),
                avatar.getLookingAt(), Math.abs(step), GameWrapperAssistant.FLOOR_SUPPORT_INSET);
    }
}
