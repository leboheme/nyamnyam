package com.aramirezochoa.nyamnyam.screen.game.run.creatures;

import com.aramirezochoa.nyamnyam.screen.game.room.CollisionWorld;
import com.aramirezochoa.nyamnyam.screen.game.room.TerrainQueries;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorController;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorStateMachine;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.DirectionType;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.VisionQueries;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeActor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeCombatComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeIntent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimePlayerComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeVisionDebugComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeWorld;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.Array;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.*;

/** Alternates patrol and observation, keeping a buffer from larger visible actors. */
final class RuntimeTurnerController implements ActorController<RuntimeActor> {
    private enum Action { PATROL, OBSERVE, TURN_PAUSE, FOLLOW, WATCH, RETREAT }

    private final CollisionWorld terrain;
    private final RuntimeWorld world;
    private final Array<RuntimeActor> visible = new Array<>(8);
    private final ActorStateMachine<RuntimeActor, Action> states = new ActorStateMachine<>();
    private RuntimeActor actor;
    private DirectionType facing;
    private DirectionType targetSide;
    private float targetDistance;
    private float senseRemaining;

    RuntimeTurnerController(CollisionWorld terrain, RuntimeWorld world, DirectionType facing) {
        this.terrain = terrain;
        this.world = world;
        this.facing = facing;
    }

    @Override public void init(RuntimeActor actor) {
        this.actor = actor;
        states.register(Action.PATROL, new MovementState<>(Action.PATROL, 1,
                TURNER_WALK_MIN_SECONDS, TURNER_WALK_MAX_SECONDS));
        states.register(Action.OBSERVE, new MovementState<>(Action.OBSERVE, 0,
                TURNER_PAUSE_MIN_SECONDS, TURNER_PAUSE_MAX_SECONDS));
        states.register(Action.TURN_PAUSE, new MovementState<>(Action.TURN_PAUSE, 0,
                TURNER_OBSTACLE_PAUSE_SECONDS, TURNER_OBSTACLE_PAUSE_SECONDS));
        states.register(Action.FOLLOW, new MovementState<>(Action.FOLLOW, 1));
        states.register(Action.WATCH, new MovementState<>(Action.WATCH, 0));
        states.register(Action.RETREAT, new MovementState<>(Action.RETREAT, -1));
        states.onEnd(Action.PATROL, Action.OBSERVE);
        states.onEnd(Action.OBSERVE, Action.PATROL);
        states.onEnd(Action.TURN_PAUSE, Action.PATROL);
        states.start(Action.TURN_PAUSE, actor);
    }

    @Override public void update(float deltaTime) {
        RuntimeIntent intent = actor.getIntentComponent().getIntent();
        intent.horizontal = 0;
        if (actor.getComponent(RuntimeCombatComponent.class).isStunned()) {
            targetSide = null;
            senseRemaining = 0;
            return;
        }
        if (!actor.getMotion().grounded) return;

        Rectangle body = actor.getCollision().bounds;
        RuntimeVisionDebugComponent vision = actor.getComponent(RuntimeVisionDebugComponent.class);
        if ((senseRemaining -= deltaTime) <= 0) {
            senseRemaining = TURNER_SENSE_INTERVAL_SECONDS;
            refreshVisibleTarget(body, vision);
        }

        if (targetSide != null) {
            Action reaction = targetDistance < TURNER_RETREAT_TILES ? Action.RETREAT
                    : targetDistance > TURNER_FOLLOW_TILES ? Action.FOLLOW : Action.WATCH;
            states.transitionTo(reaction, actor);
        } else if (states.is(Action.FOLLOW) || states.is(Action.WATCH) || states.is(Action.RETREAT)) {
            states.transitionTo(Action.OBSERVE, actor);
        }

        boolean wasPatrolling = states.is(Action.PATROL);
        states.update(actor, deltaTime);
        if (wasPatrolling && states.is(Action.OBSERVE)) facing = facing.flip();

        int movement = states.movementSign();
        if (movement != 0) {
            DirectionType heading = targetSide == null ? facing : targetSide;
            DirectionType travel = movement > 0 ? heading : heading.flip();
            float speed = states.is(Action.FOLLOW) ? TURNER_FOLLOW_SPEED_FACTOR : 1f;
            float step = CreatureType.TURNER.getWalkSpeed() * speed * deltaTime;
            if (TerrainQueries.hasWallAhead(terrain, body, travel, step)
                    || !TerrainQueries.hasGroundAhead(terrain, body, travel, step, 0)) {
                if (states.is(Action.PATROL)) {
                    facing = travel.flip();
                    states.transitionTo(Action.TURN_PAUSE, actor);
                }
            } else {
                intent.horizontal = travel == DirectionType.RIGHT ? speed : -speed;
            }
        }
        intent.facing = targetSide == null ? facing : targetSide;
        vision.setDirection(intent.facing);
    }

    private void refreshVisibleTarget(Rectangle body, RuntimeVisionDebugComponent vision) {
        float center = body.x + body.width / 2;
        VisionQueries.observe(terrain, world, actor, center, body.y + body.height * vision.getEyeHeightFraction(),
                vision.getDirection(), vision.getField(), visible);
        targetSide = null;
        targetDistance = Float.POSITIVE_INFINITY;
        for (RuntimeActor candidate : visible) {
            RuntimeCreatureComponent creature = candidate.getComponent(RuntimeCreatureComponent.class);
            if (candidate.getComponent(RuntimePlayerComponent.class) == null
                    && (creature == null || creature.getSize() == CreatureSize.SMALL)) continue;
            Rectangle other = candidate.getCollision().bounds;
            if (other.y >= body.y + body.height || other.y + other.height <= body.y) continue;
            float offset = other.x + other.width / 2 - center;
            float gap = Math.max(0, Math.abs(offset) - (body.width + other.width) / 2) / terrain.getTileSize();
            if (gap >= targetDistance) continue;
            targetDistance = gap;
            targetSide = offset >= 0 ? DirectionType.RIGHT : DirectionType.LEFT;
        }
    }
}
