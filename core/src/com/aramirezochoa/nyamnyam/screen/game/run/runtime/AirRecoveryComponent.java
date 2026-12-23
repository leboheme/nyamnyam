package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.aramirezochoa.nyamnyam.screen.game.run.ai.AirNavigation;
import com.badlogic.gdx.math.Vector2;

/** Restores free-flight bodies that start outside the full-cell navigation grid. */
public final class AirRecoveryComponent implements ActorComponent {
    private final Vector2 center = new Vector2();
    private final boolean canSteerOut;

    public AirRecoveryComponent(boolean canSteerOut) {
        this.canSteerOut = canSteerOut;
    }

    @Override public void update(float deltaTime, Actor actor) {
        ActorCollision collision = actor.getCollision();
        if (!collision.active) return;
        AirNavigation navigation = RoomSimulationContext.currentAirNavigation();
        collision.recoveringTerrain = false;
        if (navigation.isFreePosition(collision.bounds)) return;
        if (canSteerOut && navigation.findRecoveryPoint(collision.bounds, true, center)) {
            // Recovery may leave an authored directional cell using its original faces.
            collision.recoveringTerrain = true;
            return;
        }
        if (!navigation.findRecoveryPoint(collision.bounds, false, center)) return;
        actor.getTransform().position.set(center.x - collision.bounds.width / 2,
                center.y - collision.bounds.height / 2);
        actor.getMotion().clear();
        actor.syncCollisionBounds();
        actor.capturePreviousCollisionBounds();
    }
}
