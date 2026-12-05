package com.aramirezochoa.nyamnyam.screen.game.run.creatures;

import com.aramirezochoa.nyamnyam.screen.game.room.CollisionWorld;
import com.aramirezochoa.nyamnyam.screen.game.room.TerrainQueries;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.DirectionType;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeActor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeIntent;

/** Moves the practice dummy between the room's walls. */
final class RuntimeDummyPatrol implements RuntimeComponent {
    private final CollisionWorld terrain;
    private DirectionType direction;

    RuntimeDummyPatrol(CollisionWorld terrain, DirectionType direction) {
        this.terrain = terrain;
        this.direction = direction;
    }

    @Override public void update(float deltaTime, RuntimeActor actor) {
        float step = CreatureType.DUMMY.getWalkSpeed() * deltaTime;
        if (TerrainQueries.hasWallAhead(terrain, actor.getCollision().bounds, direction, step)) {
            direction = direction.flip();
        }
        RuntimeIntent intent = actor.getIntentComponent().getIntent();
        intent.facing = direction;
        intent.horizontal = direction == DirectionType.RIGHT ? 1 : -1;
    }
}
