package com.aramirezochoa.nyamnyam.screen.game.run.creatures;

import com.aramirezochoa.nyamnyam.screen.game.room.CollisionWorld;
import com.aramirezochoa.nyamnyam.screen.game.room.TerrainQueries;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorBehaviorState;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorStateSignal;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.DirectionType;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeActor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeIntent;
import com.badlogic.gdx.math.Rectangle;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.TURNER_DISTURBED_RETREAT_TILES;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.TURNER_DISTURBED_SPEED_FACTOR;

/** Backs away from a visible target or runs a fixed distance from a disturbance. */
final class TurnerRetreatState implements ActorBehaviorState<RuntimeActor, CreatureAction> {
    private final CollisionWorld terrain;
    private final TurnerWatchState watch;
    private RuntimeActor actor;
    private DirectionType escapeDirection;
    private float escapeEndX;

    TurnerRetreatState(CollisionWorld terrain, TurnerWatchState watch) {
        this.terrain = terrain;
        this.watch = watch;
    }

    void runFrom(RuntimeActor source) {
        Rectangle body = actor.getCollision().bounds;
        Rectangle origin = source.getCollision().bounds;
        escapeDirection = origin.x + origin.width / 2 < body.x + body.width / 2
                ? DirectionType.RIGHT : DirectionType.LEFT;
        float sign = escapeDirection == DirectionType.RIGHT ? 1 : -1;
        escapeEndX = body.x + sign * TURNER_DISTURBED_RETREAT_TILES * terrain.getTileSize();
        actor.getIntentComponent().getIntent().horizontal = 0;
    }

    boolean isRunningFromDisturbance() { return escapeDirection != null; }

    @Override public void enter(RuntimeActor actor) { this.actor = actor; }

    @Override public void exit() {
        actor = null;
        escapeDirection = null;
    }

    @Override public ActorStateSignal update(float deltaTime) {
        if (escapeDirection == null) return ActorStateSignal.NONE;
        Rectangle body = actor.getCollision().bounds;
        float sign = escapeDirection == DirectionType.RIGHT ? 1 : -1;
        float remaining = (escapeEndX - body.x) * sign;
        float normalStep = actor.getComponent(RuntimeCreatureComponent.class).getWalkSpeed() * deltaTime;
        float step = Math.min(remaining, normalStep * TURNER_DISTURBED_SPEED_FACTOR);
        if (remaining <= 0.01f || !actor.getMotion().grounded
                || TerrainQueries.hasWallAhead(terrain, body, escapeDirection, step)
                || !TerrainQueries.hasGroundAhead(terrain, body, escapeDirection, step, 0)) {
            watch.lookBackToward(escapeDirection.flip());
            return ActorStateSignal.COMPLETE;
        }

        RuntimeIntent intent = actor.getIntentComponent().getIntent();
        intent.facing = escapeDirection;
        if (normalStep > 0) intent.horizontal = sign * step / normalStep;
        return ActorStateSignal.NONE;
    }

    @Override public CreatureAction key() { return CreatureAction.RETREAT; }
    @Override public int movementSign() { return -1; }
}
