package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.aramirezochoa.nyamnyam.screen.game.run.ai.AirNavigation;
import com.badlogic.gdx.math.Vector2;

/** Restores free-flight bodies that start outside the flight area. */
public final class AirRecoveryComponent implements ActorComponent {
    private final Vector2 center = new Vector2();

    @Override public void update(float deltaTime, Actor actor) {
        ActorCollision collision = actor.getCollision();
        if (!collision.active) return;
        AirNavigation navigation = RoomSimulationContext.currentAirNavigation();
        if (navigation.isFreePosition(collision.bounds)) return;
        if (!navigation.findRecoveryPoint(collision.bounds, false, center)) return;
        actor.getTransform().position.set(center.x - collision.bounds.width / 2,
                center.y - collision.bounds.height / 2);
        actor.getMotion().clear();
        actor.syncCollisionBounds();
        actor.capturePreviousCollisionBounds();
    }
}
