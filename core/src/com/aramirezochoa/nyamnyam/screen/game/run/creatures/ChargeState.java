package com.aramirezochoa.nyamnyam.screen.game.run.creatures;

import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorBehaviorState;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorStateSignal;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.DirectionType;
import com.aramirezochoa.nyamnyam.screen.game.run.ai.AiTerrainQueries;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeActor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeIntent;
import com.badlogic.gdx.math.Rectangle;

/** Advances in a fixed direction until blocked, timed out or required footing is lost. */
final class ChargeState implements ActorBehaviorState<RuntimeActor, CreatureAction> {
    private final float speedFactor;
    private final float duration;
    private final boolean requiresGround;
    private RuntimeActor actor;
    private float sourceX = Float.NaN;
    private float remaining;

    ChargeState(float speedFactor, float duration, boolean requiresGround) {
        this.speedFactor = speedFactor;
        this.duration = duration;
        this.requiresGround = requiresGround;
    }

    void aimAt(RuntimeActor source) { sourceX = centerX(source); }

    @Override public CreatureAction key() { return CreatureAction.CHARGE; }

    @Override public void enter(RuntimeActor actor) {
        this.actor = actor;
        remaining = duration;
        if (!Float.isNaN(sourceX)) {
            float offset = sourceX - centerX(actor);
            if (offset != 0)
                actor.getIntentComponent().getIntent().facing = offset < 0 ? DirectionType.LEFT : DirectionType.RIGHT;
            sourceX = Float.NaN;
        }
    }

    @Override public void exit() { actor = null; }

    @Override public ActorStateSignal update(float dt) {
        if (remaining <= 0 || !hasRequiredFooting()) return ActorStateSignal.COMPLETE;
        RuntimeIntent intent = actor.getIntentComponent().getIntent();
        float step = actor.getComponent(RuntimeCreatureComponent.class).getWalkSpeed() * speedFactor * dt;
        if (AiTerrainQueries.hasWallAhead(actor, intent.facing, step)) return ActorStateSignal.COMPLETE;
        remaining -= dt;
        intent.horizontal = intent.facing == DirectionType.RIGHT ? speedFactor : -speedFactor;
        return ActorStateSignal.NONE;
    }

    boolean hasRequiredFooting() { return !requiresGround || actor.getMotion().grounded; }

    @Override public int movementSign() {
        return actor == null ? 0 : (int) Math.signum(actor.getIntentComponent().getIntent().horizontal);
    }

    private static float centerX(RuntimeActor actor) {
        Rectangle bounds = actor.getCollision().bounds;
        return bounds.x + bounds.width / 2;
    }
}
