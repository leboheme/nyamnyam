package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.badlogic.gdx.math.Vector2;

/** Restores free-flight bodies that cannot leave an invalid position through normal physics. */
public final class AirRecoveryComponent implements ActorComponent {
    private final Vector2 center = new Vector2();

    @Override public void update(float deltaTime, Actor actor) {
        if (!actor.getCollision().active || !RoomSimulationContext.currentAirNavigation()
                .embeddedPosition(actor.getCollision().bounds, center)) return;
        actor.getTransform().position.set(center.x - actor.getCollision().bounds.width / 2,
                center.y - actor.getCollision().bounds.height / 2);
        actor.getMotion().clear();
        actor.syncCollisionBounds();
        actor.capturePreviousCollisionBounds();
    }
}
