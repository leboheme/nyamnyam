package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.aramirezochoa.nyamnyam.Constant;
import com.aramirezochoa.nyamnyam.media.MediaManager;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomInstance;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomLedge;
import com.aramirezochoa.nyamnyam.screen.game.room.TerrainQueries;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.DirectionType;
import com.badlogic.gdx.math.Rectangle;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.NYAM_CROUCH_WALK_FACTOR;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.NYAM_EDGE_JUMP_BUFFER_SECONDS;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.NYAM_EDGE_JUMP_COYOTE_SECONDS;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.NYAM_GROUND_JUMP_APEX_TILES;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.NYAM_LOGICAL_HEIGHT;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.NYAM_REBOUND_JUMP_APEX_TILES;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.ROOM_RUNTIME_GRAVITY;

/** Owns Nyam’s posture, ground jump and one new-press air jump near room supports. */
public final class RuntimePlayerMotor implements RuntimeRebound {
    enum ReboundKind { SIDE, TOP, BOTTOM }

    record ReboundPose(ReboundKind kind, DirectionType supportDirection) { }

    private static final float GROUND_JUMP_SPEED =
            (float) Math.sqrt(2 * ROOM_RUNTIME_GRAVITY * NYAM_GROUND_JUMP_APEX_TILES);
    private static final float REBOUND_JUMP_SPEED =
            (float) Math.sqrt(2 * ROOM_RUNTIME_GRAVITY * NYAM_REBOUND_JUMP_APEX_TILES);

    private final MediaManager media;
    private boolean jumpHeld, airJumpReady;
    private boolean crouched;
    private RoomLedge reboundSlabEdge;
    private ReboundPose reboundPose;
    private RoomInstance edgeJumpRoom;
    private RoomInstance.AirJumpSupport recentEdgeSupport;
    private float edgeJumpBuffer, edgeJumpCoyote;
    private boolean groundedOnPlatform, dropJumpHeld;
    private float droppedPlatformTop = Float.NaN;

    RuntimePlayerMotor(MediaManager media) { this.media = media; }

    boolean isCrouched() { return crouched; }

    ReboundPose getReboundPose() { return reboundPose; }

    @Override public boolean canRebound(RuntimeActor actor) {
        return !actor.getComponent(RuntimePlayerComponent.class).isDefeated()
                && !crouched;
    }

    @Override public void rebound(RuntimeActor actor) {
        reboundSlabEdge = null;
        reboundPose = new ReboundPose(ReboundKind.BOTTOM, null);
        droppedPlatformTop = Float.NaN;
        clearEdgeJumpWindow();
        jump(actor.getMotion(), REBOUND_JUMP_SPEED);
        airJumpReady = true;
    }

    @Override public void update(float deltaTime, RuntimeActor actor) {
        if (actor.getComponent(RuntimePlayerComponent.class).isDefeated()) return;
        RuntimeIntent intent = actor.getIntentComponent().getIntent();
        RuntimeMotion motion = actor.getMotion();
        RuntimeTransform transform = actor.getTransform();
        RoomInstance room = RuntimeExecutionContext.currentRoom();
        boolean grounded = motion.grounded;
        if (edgeJumpRoom != room || grounded) {
            clearEdgeJumpWindow();
            reboundPose = null;
        }
        edgeJumpRoom = room;
        if (grounded) airJumpReady = true;
        if (!intent.jump) dropJumpHeld = false;
        if (motion.grounded || transform.position.y < droppedPlatformTop - Constant.COLLISION_EPSILON) {
            droppedPlatformTop = Float.NaN;
        }
        updatePosture(actor, motion.grounded && intent.crouch && !intent.jump);
        if (motion.grounded && groundedOnPlatform && intent.crouch && intent.jump && !jumpHeld) {
            droppedPlatformTop = actor.getCollision().bounds.y;
            dropJumpHeld = true;
            reboundSlabEdge = null;
            airJumpReady = false;
            motion.grounded = false;
        } else if (!crouched && intent.jump && !dropJumpHeld) {
            if (motion.grounded) {
                reboundSlabEdge = null;
                jump(motion, GROUND_JUMP_SPEED);
            }
        }
        if (!grounded && !crouched && airJumpReady && !dropJumpHeld) {
            updateEdgeJump(deltaTime, room, actor, intent);
        }

        float walkSpeed = Constant.AVATAR_WALK_VELOCITY * (crouched ? NYAM_CROUCH_WALK_FACTOR : 1f);
        motion.setMovementX(intent.horizontal * walkSpeed);
        jumpHeld = intent.jump;
    }

    private void updateEdgeJump(float deltaTime, RoomInstance room, RuntimeActor actor, RuntimeIntent intent) {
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
        } else if (edgeJumpCoyote > 0 && canUseRecentEdge(body)) {
            support = recentEdgeSupport;
        }

        if (edgeJumpBuffer > 0 && support != null) {
            reboundSlabEdge = support.slabEdge();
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

    private boolean canUseRecentEdge(Rectangle body) {
        RoomLedge slab = recentEdgeSupport.slabEdge();
        if (slab == null) return true;
        // A late press may still bounce, provided aligning with the slab needs only a small correction.
        return slab.side() == RoomLedge.Side.LEFT
                ? body.x + body.width <= slab.x() + 2 * slab.width()
                : body.x >= slab.x() - slab.width();
    }

    private void clearEdgeJumpWindow() {
        recentEdgeSupport = null;
        edgeJumpBuffer = 0;
        edgeJumpCoyote = 0;
    }

    void setGroundedOnPlatform(boolean groundedOnPlatform) {
        this.groundedOnPlatform = groundedOnPlatform;
    }

    boolean ignoresPlatformTop(float top) { return droppedPlatformTop == top; }

    float limitSlabReboundX(Rectangle bounds, float dx, float verticalSpeed) {
        RoomLedge edge = reboundSlabEdge;
        if (edge == null) return dx;
        if (verticalSpeed <= 0 || bounds.y >= edge.y() + edge.height()) {
            reboundSlabEdge = null;
            return dx;
        }

        if (edge.side() == RoomLedge.Side.LEFT) {
            return Math.min(dx, edge.x() + edge.width() - (bounds.x + bounds.width));
        }
        return Math.max(dx, edge.x() - bounds.x);
    }

    private void updatePosture(RuntimeActor actor, boolean wantsCrouch) {
        if (!actor.getCollision().active) return;

        if (wantsCrouch == crouched) return;
        if (!wantsCrouch) {
            Rectangle body = actor.getCollision().bounds;
            if (!TerrainQueries.isAreaClear(RuntimeExecutionContext.currentTerrain(),
                    body.x, body.y + body.height, body.width, NYAM_LOGICAL_HEIGHT - body.height)) return;
        }

        crouched = wantsCrouch;
        actor.getTransform().size.y = crouched ? NYAM_LOGICAL_HEIGHT / 2 : NYAM_LOGICAL_HEIGHT;
        actor.syncCollisionBounds();
    }

    private void jump(RuntimeMotion motion, float speed) {
        motion.velocity.y = speed;
        motion.inertia.y = 0;
        motion.grounded = false;
        media.playSound(MediaManager.SOUND_JUMP);
    }
}
