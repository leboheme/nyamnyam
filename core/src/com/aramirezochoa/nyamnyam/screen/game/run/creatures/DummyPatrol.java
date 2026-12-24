package com.aramirezochoa.nyamnyam.screen.game.run.creatures;

import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorStateMachine;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.DirectionType;
import com.aramirezochoa.nyamnyam.screen.game.run.ai.AiQueries;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Actor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Intent;

/** Patrols the practice dummy between walls and platform edges. */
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
        Intent intent = actor.getIntentComponent().getIntent();
        if (blocked(actor, direction, step)) {
            DirectionType opposite = direction.flip();
            if (blocked(actor, opposite, step)) {
                intent.horizontal = 0;
                return;
            }
            direction = opposite;
        }
        intent.facing = direction;
        intent.horizontal = direction == DirectionType.RIGHT ? 1 : -1;
    }

    private boolean blocked(Actor actor, DirectionType direction, float step) {
        return AiQueries.hasWallAhead(actor, direction, step)
                || (actor.getMotion().grounded && !AiQueries.hasGroundAhead(actor, direction, step));
    }
}
