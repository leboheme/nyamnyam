package com.aramirezochoa.nyamnyam.screen.game.run.creatures;

import com.aramirezochoa.nyamnyam.screen.game.room.CollisionWorld;
import com.aramirezochoa.nyamnyam.screen.game.room.TerrainQueries;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorController;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.DirectionType;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeActor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeIntent;

/** Moves the practice dummy between the room's walls. */
final class RuntimeDummyPatrol implements ActorController<RuntimeActor> {
    private final CollisionWorld terrain;
    private DirectionType direction;
    private RuntimeActor actor;

    RuntimeDummyPatrol(CollisionWorld terrain, DirectionType direction) {
        this.terrain = terrain;
        this.direction = direction;
    }

    @Override public void init(RuntimeActor actor) {
        this.actor = actor;
        CreatureStateMachineFactory.create(actor, CreatureAction.PATROL, null,
                states -> states.register(CreatureAction.PATROL, new MovementState<>(CreatureAction.PATROL, 1)),
                this);
    }

    @Override public void update(float deltaTime) {
        float step = actor.getComponent(RuntimeCreatureComponent.class).getWalkSpeed() * deltaTime;
        if (TerrainQueries.hasWallAhead(terrain, actor.getCollision().bounds, direction, step)) {
            direction = direction.flip();
        }
        RuntimeIntent intent = actor.getIntentComponent().getIntent();
        intent.facing = direction;
        intent.horizontal = direction == DirectionType.RIGHT ? 1 : -1;
    }
}
