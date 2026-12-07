package com.aramirezochoa.nyamnyam.screen.game.run.creatures;

import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorBehaviorState;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorStateSignal;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.DirectionType;
import com.aramirezochoa.nyamnyam.screen.game.run.ai.AiQueries;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeActor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeIntent;
import com.badlogic.gdx.math.Rectangle;

/** Runs away from an impact for a fixed time, turning at walls and crossing edges. */
final class PanicState implements ActorBehaviorState<RuntimeActor, CreatureAction> {
    private final float duration;
    private final float speedFactor;
    private RuntimeActor actor;
    private float sourceX;
    private float remaining;

    PanicState(float duration, float speedFactor) {
        this.duration = duration;
        this.speedFactor = speedFactor;
    }

    void fleeFrom(RuntimeActor source) {
        Rectangle bounds = source.getCollision().bounds;
        sourceX = bounds.x + bounds.width / 2;
    }

    @Override public CreatureAction key() { return CreatureAction.PANIC; }

    @Override public void enter(RuntimeActor actor) {
        this.actor = actor;
        remaining = duration;
        Rectangle bounds = actor.getCollision().bounds;
        float offset = sourceX - (bounds.x + bounds.width / 2);
        RuntimeIntent intent = actor.getIntentComponent().getIntent();
        intent.facing = offset == 0 ? intent.facing.flip() : offset < 0 ? DirectionType.RIGHT : DirectionType.LEFT;
    }

    @Override public void exit() { actor = null; }

    @Override public ActorStateSignal update(float dt) {
        remaining -= dt;
        if (remaining <= 0) return ActorStateSignal.COMPLETE;
        RuntimeIntent intent = actor.getIntentComponent().getIntent();
        AiQueries.Context ai = AiQueries.createContext(actor);
        float step = actor.getComponent(RuntimeCreatureComponent.class).getWalkSpeed() * speedFactor * dt;
        if (ai.hasWallAhead(intent.facing, step)) {
            intent.facing = intent.facing.flip();
            if (ai.hasWallAhead(intent.facing, step)) return ActorStateSignal.NONE;
        }
        intent.horizontal = intent.facing == DirectionType.RIGHT ? speedFactor : -speedFactor;
        return ActorStateSignal.NONE;
    }

    @Override public int movementSign() {
        return actor == null ? 0 : (int) Math.signum(actor.getIntentComponent().getIntent().horizontal);
    }
}
