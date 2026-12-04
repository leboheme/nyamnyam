package com.aramirezochoa.nyamnyam.screen.game.run.creatures;

import com.aramirezochoa.nyamnyam.screen.game.room.CollisionWorld;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorBehaviorState;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorStateSignal;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.DirectionType;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.VisionQueries;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeActor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimePlayerComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeVisionDebugComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeWorld;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.Array;

import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.WALKER_FATAL_PROXIMITY_SECONDS;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.WALKER_SENSE_INTERVAL_SECONDS;

/** Checks whether the threat stays visible and close long enough for Walker to panic. */
final class WalkerFatalProximityState implements ActorBehaviorState<RuntimeActor, CreatureAction> {
    private final CollisionWorld terrain;
    private final RuntimeWorld world;
    private final Supplier<DirectionType> facing;
    private final Array<RuntimeActor> visible;
    private final BooleanSupplier playerWithinBurstRadius;
    private final Runnable onThreatLost;

    private RuntimeActor actor;
    private float remaining;
    private float nextObservation;

    WalkerFatalProximityState(CollisionWorld terrain, RuntimeWorld world, Supplier<DirectionType> facing,
                              Array<RuntimeActor> visible, BooleanSupplier playerWithinBurstRadius,
                              Runnable onThreatLost) {
        this.terrain = terrain;
        this.world = world;
        this.facing = facing;
        this.visible = visible;
        this.playerWithinBurstRadius = playerWithinBurstRadius;
        this.onThreatLost = onThreatLost;
    }

    @Override public void enter(RuntimeActor actor) {
        this.actor = actor;
        remaining = WALKER_FATAL_PROXIMITY_SECONDS;
        nextObservation = 0;
    }

    @Override public void exit() { actor = null; }

    @Override public ActorStateSignal update(float deltaTime) {
        nextObservation -= deltaTime;
        if (nextObservation <= 0) {
            nextObservation = WALKER_SENSE_INTERVAL_SECONDS;
            RuntimeVisionDebugComponent vision = actor.getComponent(RuntimeVisionDebugComponent.class);
            Rectangle body = actor.getCollision().bounds;
            VisionQueries.observe(terrain, world, actor, body.x + body.width / 2,
                    body.y + body.height * vision.getEyeHeightFraction(), facing.get(), vision.getField(), visible);
        }
        boolean seesPlayer = false;
        for (RuntimeActor candidate : visible) {
            if (candidate.getComponent(RuntimePlayerComponent.class) != null
                    && candidate.getLifecycle().isActive() && candidate.getCollision().active) {
                seesPlayer = true;
                break;
            }
        }
        if (!seesPlayer || !playerWithinBurstRadius.getAsBoolean()) {
            onThreatLost.run();
            return ActorStateSignal.NONE;
        }
        remaining -= deltaTime;
        return remaining <= 0 ? ActorStateSignal.COMPLETE : ActorStateSignal.NONE;
    }

    @Override public CreatureAction key() { return CreatureAction.FATAL_PROXIMITY; }
    @Override public int movementSign() { return 0; }
}
