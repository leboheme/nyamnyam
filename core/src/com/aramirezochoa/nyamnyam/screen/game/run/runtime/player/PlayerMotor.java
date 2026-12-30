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

    private static final float GROUND_JUMP_SPEED =
            (float) Math.sqrt(2 * ROOM_RUNTIME_GRAVITY * NYAM_GROUND_JUMP_APEX_METERS);
    private static final float REBOUND_JUMP_SPEED =
            (float) Math.sqrt(2 * ROOM_RUNTIME_GRAVITY * NYAM_REBOUND_JUMP_APEX_METERS);
    private static final float CEILING_SLIDE_SECONDS = 0.25f;
    private static final float CEILING_SLIDE_MAX_HEIGHT = 4 * TILE_SIZE;

    private final MediaManager media;
    private boolean jumpHeld, airJumpReady;
    private boolean crouched;
    private boolean ceilingSlide, ceilingPosture, groundJumpActive;
    private float ceilingSlideRemaining, jumpStartY;
    private ReboundPose reboundPose;
    private RoomInstance edgeJumpRoom;
    private RoomInstance.AirJumpSupport recentEdgeSupport;
    private float edgeJumpBuffer, edgeJumpCoyote;

    PlayerMotor(MediaManager media) {
        this.media = media;
    }

    boolean isCrouched() { return crouched; }
    boolean isCeilingSliding() { return ceilingSlide; }

    @Override public void onTerrainContact(Actor actor, float normalX, float normalY) {
        Rectangle bounds = actor.getCollision().bounds;
        float ceilingHeight = bounds.y + bounds.height - jumpStartY;
        if (normalY != -1 || !groundJumpActive || ceilingHeight >= CEILING_SLIDE_MAX_HEIGHT - 0.001f
                || !actor.getIntentComponent().getIntent().jump) return;
        groundJumpActive = false;
        ceilingSlide = true;
        ceilingPosture = true;
        ceilingSlideRemaining = CEILING_SLIDE_SECONDS;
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
        if (edgeJumpRoom != room || motion.velocity.y <= 0) groundJumpActive = false;
        if (ceilingSlide) {
            ceilingSlideRemaining -= deltaTime;
            Rectangle bounds = actor.getCollision().bounds;
            boolean hasCeiling = !TerrainQueries.canTravel(RoomSimulationContext.currentTerrain(),
                    bounds.x, bounds.y, bounds.width, bounds.height, 0, 0.02f);
            if (ceilingSlideRemaining <= 0 || !hasCeiling) {
                ceilingSlide = false;
            } else {
                // Physics applies gravity after actor updates.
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
        if (!ceilingSlide) updatePosture(actor, motion.grounded && intent.crouch && !intent.jump);
        if (RoomSimulationContext.currentPlayerInput().drop && actor.tryDropThroughPlatform()) {
            airJumpReady = false;
        } else if (!crouched && intent.jump) {
            if (motion.grounded) {
                jump(motion, GROUND_JUMP_SPEED);
                jumpStartY = actor.getTransform().position.y;
                groundJumpActive = true;
            }
        }
        if (!grounded && !crouched && airJumpReady) {
            updateEdgeJump(deltaTime, room, actor, intent);
        }

        float speed = NYAM_BASE_MOVE_METERS_PER_SECOND
                + actor.getComponent(PlayerComponent.class).getStat(Stat.SPEED);
        if (crouched && !ceilingSlide) speed *= NYAM_CROUCH_WALK_FACTOR;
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
            if (ceilingPosture && !actor.getMotion().grounded) y -= NYAM_LOGICAL_HEIGHT / 2;
            if (!TerrainQueries.isAreaClear(RoomSimulationContext.currentTerrain(),
                    body.x, y, body.width, NYAM_LOGICAL_HEIGHT)) return;
            actor.getTransform().position.y = y;
            ceilingPosture = false;
        }
        crouched = wantsCrouch;
        actor.getTransform().size.y = crouched ? NYAM_LOGICAL_HEIGHT / 2 : NYAM_LOGICAL_HEIGHT;
        actor.syncCollisionBounds();
    }

    private void jump(Motion motion, float speed) {
        motion.velocity.y = speed;
        motion.inertia.y = 0;
        motion.grounded = false;
        ceilingSlide = false;
        media.playSound(MediaManager.SOUND_JUMP);
    }
}
