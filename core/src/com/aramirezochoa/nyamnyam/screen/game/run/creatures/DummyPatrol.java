package com.aramirezochoa.nyamnyam.screen.game.run.creatures;

import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorStateMachine;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.DirectionType;
import com.aramirezochoa.nyamnyam.screen.game.run.ai.AiQueries;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Actor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Intent;

/** Moves the practice dummy between the room's walls. */
final class DummyPatrol implements CreatureBrain {
    private DirectionType direction;

    DummyPatrol(DirectionType direction) {
        this.direction = direction;
    }

    @Override public void init(Actor actor, ActorStateMachine<Actor, CreatureAction> states) {
        states.register(CreatureAction.PATROL, new MovementState<>(CreatureAction.PATROL, 1));
    }

    @Override public void update(Actor actor, ActorStateMachine<Actor, CreatureAction> states,
                                 float deltaTime) {
        float step = actor.getComponent(CreatureComponent.class).getWalkSpeed() * deltaTime;
        if (AiQueries.hasWallAhead(actor, direction, step)) {
            direction = direction.flip();
        }
        Intent intent = actor.getIntentComponent().getIntent();
        intent.facing = direction;
        intent.horizontal = direction == DirectionType.RIGHT ? 1 : -1;
    }
}
