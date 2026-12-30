package com.aramirezochoa.nyamnyam.screen.game.run.runtime.player;

import com.aramirezochoa.nyamnyam.media.MediaManager;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomInstance;
import com.aramirezochoa.nyamnyam.screen.game.room.TerrainQueries;
import com.aramirezochoa.nyamnyam.screen.game.run.CharacterStats.Stat;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.DirectionType;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Actor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.GroundMovement;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Intent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Motion;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.MovementHandler;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Rebound;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RoomSimulationContext;
import com.badlogic.gdx.math.Rectangle;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.NYAM_BASE_MOVE_METERS_PER_SECOND;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.NYAM_CROUCH_HEIGHT;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.NYAM_CROUCH_WALK_FACTOR;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.NYAM_EDGE_JUMP_BUFFER_SECONDS;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.NYAM_EDGE_JUMP_COYOTE_SECONDS;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.NYAM_GROUND_ACCELERATION_SECONDS;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.NYAM_GROUND_BRAKING_SECONDS;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.NYAM_GROUND_JUMP_APEX_METERS;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.NYAM_GROUND_TURN_SECONDS;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.NYAM_LOGICAL_HEIGHT;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.NYAM_REBOUND_JUMP_APEX_METERS;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.ROOM_RUNTIME_GRAVITY;
import static com.aramirezochoa.nyamnyam.Constant.TILE_SIZE;

/** Owns Nyam’s movement, posture and jumps. */
public final class PlayerMotor implements Rebound, MovementHandler {
    enum ReboundKind { SIDE, TOP, BOTTOM }

    record ReboundPose(ReboundKind kind, DirectionType supportDirection) { }

    private static final float SHORT_JUMP_HEIGHT = NYAM_GROUND_JUMP_APEX_METERS / 2;
    private static final float SHORT_JUMP_DECISION_HEIGHT = 0.45f;
    private static final float SHORT_JUMP_FALL_EASE_SECONDS = 0.04f;
    private static final float GROUND_JUMP_SPEED =
            (float) Math.sqrt(2 * ROOM_RUNTIME_GRAVITY * NYAM_GROUND_JUMP_APEX_METERS);
    private static final float REBOUND_JUMP_SPEED =
            (float) Math.sqrt(2 * ROOM_RUNTIME_GRAVITY * NYAM_REBOUND_JUMP_APEX_METERS);
    private static final float CEILING_HOLD_SECONDS = 0.25f;
    private static final float CEILING_HOLD_MAX_HEIGHT = 4 * TILE_SIZE;

    private final MediaManager media;
    private boolean jumpHeld, airJumpReady;
    private boolean crouched;
    private boolean ceilingHold, groundJumpActive, shortJump;
    private float ceilingHoldRemaining, jumpStartY;
    private float shortJumpBrakeDuration, shortJumpTimeToApex;
    private ReboundPose reboundPose;
    private RoomInstance edgeJumpRoom;
    private RoomInstance.AirJumpSupport recentEdgeSupport;
    private float edgeJumpBuffer, edgeJumpCoyote;

    PlayerMotor(MediaManager media) {
        this.media = media;
    }

    boolean isCrouched() { return crouched; }
    @Override public void onTerrainContact(Actor actor, float normalX, float normalY) {
        float ceilingHeight = actor.getCollision().bounds.y + actor.getCollision().bounds.height - jumpStartY;
        if (normalY != -1 || !groundJumpActive || ceilingHeight >= CEILING_HOLD_MAX_HEIGHT
                || !actor.getIntentComponent().getIntent().jump) return;
        ceilingHold = true;
        ceilingHoldRemaining = CEILING_HOLD_SECONDS;
        groundJumpActive = false;
        actor.getTransform().position.y += NYAM_LOGICAL_HEIGHT / 2;
        actor.getTransform().size.y = NYAM_LOGICAL_HEIGHT / 2;
        actor.syncCollisionBounds();
        crouched = true;
        reboundPose = null;
    }

    ReboundPose getReboundPose() { return reboundPose; }

    @Override public boolean canRebound(Actor actor) {
        return !actor.getComponent(PlayerComponent.class).isDefeated()
                && !crouched;
    }

    @Override public void rebound(Actor actor) {
        groundJumpActive = false;
        shortJump = false;
        reboundPose = new ReboundPose(ReboundKind.BOTTOM, null);
        actor.getMotion().droppedPlatformTop = Float.NaN;
        clearEdgeJumpWindow();
        jump(actor.getMotion(), REBOUND_JUMP_SPEED);
        airJumpReady = true;
    }

    private static final GroundMovement GROUND_MOVEMENT =
            new GroundMovement(NYAM_GROUND_ACCELERATION_SECONDS, NYAM_GROUND_BRAKING_SECONDS);
    private static final GroundMovement GROUND_TURN =
            new GroundMovement(NYAM_GROUND_ACCELERATION_SECONDS, NYAM_GROUND_TURN_SECONDS);

    @Override public void update(float deltaTime, Actor actor) {
        if (actor.getComponent(PlayerComponent.class).isDefeated()) {
            return;
        }
        Intent intent = actor.getIntentComponent().getIntent();
        Motion motion = actor.getMotion();
        RoomInstance room = RoomSimulationContext.currentRoom();
        if (motion.grounded || motion.inertia.y != 0) groundJumpActive = false;
        if (groundJumpActive && deltaTime > 0) {
            updateGroundJump(motion, actor.getTransform().position.y - jumpStartY, intent.jump, deltaTime);
        }
        if (ceilingHold) {
            ceilingHoldRemaining -= deltaTime;
            Rectangle bounds = actor.getCollision().bounds;
            boolean ceiling = !TerrainQueries.canTravel(RoomSimulationContext.currentTerrain(),
                    bounds.x, bounds.y, bounds.width, bounds.height, 0, 0.02f);
            if (!intent.jump || ceilingHoldRemaining <= 0 || !ceiling) {
                ceilingHold = false;
            } else {
                // Physics applies gravity after this component updates.
                motion.velocity.y = ROOM_RUNTIME_GRAVITY * deltaTime;
                motion.inertia.y = 0;
            }
        }
        boolean grounded = motion.grounded;
        if (edgeJumpRoom != room || grounded) {
            clearEdgeJumpWindow();
            reboundPose = null;
        }
        edgeJumpRoom = room;
        if (grounded) airJumpReady = true;
        if (!ceilingHold) updatePosture(actor, motion.grounded && intent.crouch && !intent.jump);
        if (RoomSimulationContext.currentPlayerInput().drop && actor.tryDropThroughPlatform()) {
            airJumpReady = false;
        } else if (!crouched && intent.jump) {
            if (motion.grounded) {
                jump(motion, GROUND_JUMP_SPEED);
                jumpStartY = actor.getTransform().position.y;
                groundJumpActive = true;
                shortJump = false;
            }
        }
        if (!grounded && !crouched && airJumpReady) {
            updateEdgeJump(deltaTime, room, actor, intent);
        }

        float speed = NYAM_BASE_MOVE_METERS_PER_SECOND
                + actor.getComponent(PlayerComponent.class).getStat(Stat.SPEED);
        if (crouched && !ceilingHold) speed *= NYAM_CROUCH_WALK_FACTOR;
        float maxMovement = speed;
        float targetMovement = intent.horizontal * maxMovement;
        if (motion.grounded) {
            float currentMovement = motion.velocity.x - motion.inertia.x;
            GroundMovement movement = currentMovement * targetMovement < 0 ? GROUND_TURN : GROUND_MOVEMENT;
            targetMovement = movement.approach(currentMovement, targetMovement, maxMovement, deltaTime);
        }
        motion.setMovementX(targetMovement);
        jumpHeld = intent.jump;
    }

    private void updateGroundJump(Motion motion, float height, boolean held, float deltaTime) {
        float gravityStep = ROOM_RUNTIME_GRAVITY * deltaTime;
        if (shortJump && shortJumpTimeToApex <= 0) {
            // Restore gravity from half to full over the first 40 ms of descent.
            if (shortJumpTimeToApex == 0) motion.velocity.y = 0;
            float remaining = SHORT_JUMP_FALL_EASE_SECONDS + shortJumpTimeToApex;
            float step = Math.min(deltaTime, remaining);
            float relief = 0.5f * (remaining - step * 0.5f) / SHORT_JUMP_FALL_EASE_SECONDS;
            motion.velocity.y += ROOM_RUNTIME_GRAVITY * step * relief;
            shortJumpTimeToApex -= deltaTime;
            if (remaining <= deltaTime) groundJumpActive = false;
            return;
        }
        if (motion.velocity.y <= 0) {
            groundJumpActive = false;
            return;
        }
        float brakingDistance = SHORT_JUMP_HEIGHT - SHORT_JUMP_DECISION_HEIGHT;
        if (!shortJump) {
            float distance = SHORT_JUMP_DECISION_HEIGHT - height;
            float speed = motion.velocity.y - gravityStep;
            if (held || distance <= 0 || speed * deltaTime < distance) return;

            // Include the part of this step before the feet cross the decision height.
            shortJump = true;
            shortJumpBrakeDuration = 2 * brakingDistance / speed;
            shortJumpTimeToApex = distance / speed + shortJumpBrakeDuration;
        }
        // Constant deceleration to rest. Physics applies gravity before displacement.
        shortJumpTimeToApex = Math.max(0, shortJumpTimeToApex - deltaTime);
        float fraction = shortJumpTimeToApex / shortJumpBrakeDuration;
        float targetHeight = SHORT_JUMP_HEIGHT - brakingDistance * fraction * fraction;
        motion.velocity.y = (targetHeight - height) / deltaTime + gravityStep;
    }

    private void updateEdgeJump(float deltaTime, RoomInstance room, Actor actor, Intent intent) {
        edgeJumpBuffer -= deltaTime;
        edgeJumpCoyote -= deltaTime;
        if (intent.jump && !jumpHeld) edgeJumpBuffer = NYAM_EDGE_JUMP_BUFFER_SECONDS;

        Rectangle body = actor.getCollision().bounds;
        boolean towardRight = intent.horizontal == 0 ? intent.facing == DirectionType.RIGHT : intent.horizontal > 0;
        RoomInstance.AirJumpSupport support =
                room.findAirJumpSupport(body.x, body.y, body.width, body.height, towardRight);
        if (support != null) {
            recentEdgeSupport = support;
            edgeJumpCoyote = NYAM_EDGE_JUMP_COYOTE_SECONDS;
        } else if (edgeJumpCoyote > 0) {
            support = recentEdgeSupport;
        }

        if (edgeJumpBuffer > 0 && support != null) {
            groundJumpActive = false;
            shortJump = false;
            reboundPose = switch (support.side()) {
                case LEFT -> new ReboundPose(ReboundKind.SIDE, DirectionType.RIGHT);
                case RIGHT -> new ReboundPose(ReboundKind.SIDE, DirectionType.LEFT);
                case TOP -> new ReboundPose(ReboundKind.TOP, null);
            };
            jump(actor.getMotion(), REBOUND_JUMP_SPEED);
            airJumpReady = false;
            clearEdgeJumpWindow();
        }
    }

    private void clearEdgeJumpWindow() {
        recentEdgeSupport = null;
        edgeJumpBuffer = 0;
        edgeJumpCoyote = 0;
    }

    private void updatePosture(Actor actor, boolean wantsCrouch) {
        if (!actor.getCollision().active) return;

        if (wantsCrouch == crouched) return;

        if (!wantsCrouch) {
            Rectangle body = actor.getCollision().bounds;
            float y = body.y;
            // After hanging, expand downwards so the head stays below the ceiling.
            if (!actor.getMotion().grounded) y -= NYAM_LOGICAL_HEIGHT / 2;
            if (!TerrainQueries.isAreaClear(RoomSimulationContext.currentTerrain(),
                    body.x, y, body.width, NYAM_LOGICAL_HEIGHT)) return;
            actor.getTransform().position.y = y;
        }
        crouched = wantsCrouch;
        actor.getTransform().size.y = crouched ? NYAM_CROUCH_HEIGHT : NYAM_LOGICAL_HEIGHT;
        actor.syncCollisionBounds();
    }

    private void jump(Motion motion, float speed) {
        motion.velocity.y = speed;
        motion.inertia.y = 0;
        motion.grounded = false;
        ceilingHold = false;
        media.playSound(MediaManager.SOUND_JUMP);
    }
}
