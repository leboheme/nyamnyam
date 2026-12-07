package com.aramirezochoa.nyamnyam.screen.game.run.creatures;

import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorBehaviorState;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorStateSignal;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.DirectionType;
import com.aramirezochoa.nyamnyam.screen.game.run.ai.AiQueries;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeActor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeIntent;
import com.badlogic.gdx.math.MathUtils;

/** Walks on supported terrain with pauses and turns at obstacles. */
final class PatrolState implements ActorBehaviorState<RuntimeActor, CreatureAction> {
    private final float minWalkSeconds;
    private final float maxWalkSeconds;
    private final float pauseSeconds;
    private RuntimeActor actor;
    private float remaining;
    private boolean paused;

    PatrolState(float minWalkSeconds, float maxWalkSeconds, float pauseSeconds) {
        this.minWalkSeconds = minWalkSeconds;
        this.maxWalkSeconds = maxWalkSeconds;
        this.pauseSeconds = pauseSeconds;
    }

    @Override public CreatureAction key() { return CreatureAction.PATROL; }

    @Override public void enter(RuntimeActor actor) {
        this.actor = actor;
        startWalking();
    }

    @Override public void exit() { actor = null; }

    @Override public ActorStateSignal update(float dt) {
        if (!actor.getMotion().grounded) return ActorStateSignal.NONE;
        remaining -= dt;
        if (paused) {
            if (remaining > 0) return ActorStateSignal.NONE;
            startWalking();
        }

        RuntimeIntent intent = actor.getIntentComponent().getIntent();
        AiQueries.Context ai = AiQueries.createContext(actor);
        float step = actor.getComponent(RuntimeCreatureComponent.class).getWalkSpeed() * dt;
        if (remaining <= 0 || ai.hasWallAhead(intent.facing, step) || !ai.hasGroundAhead(intent.facing, step)) {
            intent.facing = intent.facing.flip();
            paused = true;
            remaining = pauseSeconds;
        } else {
            intent.horizontal = intent.facing == DirectionType.RIGHT ? 1 : -1;
        }
        return ActorStateSignal.NONE;
    }

    @Override public int movementSign() {
        return actor == null ? 0 : (int) Math.signum(actor.getIntentComponent().getIntent().horizontal);
    }

    private void startWalking() {
        paused = false;
        remaining = MathUtils.random(minWalkSeconds, maxWalkSeconds);
    }
}
