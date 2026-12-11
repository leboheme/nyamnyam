package com.aramirezochoa.nyamnyam.screen.game.run.runtime.player;

import com.aramirezochoa.nyamnyam.media.MediaManager;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomInstance;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomLedge;
import com.aramirezochoa.nyamnyam.screen.game.room.TerrainQueries;
import com.aramirezochoa.nyamnyam.screen.game.room.terrain.RoomPlatformMap;
import com.aramirezochoa.nyamnyam.screen.game.run.CharacterStats.Stat;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.DirectionType;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Actor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Intent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Motion;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Rebound;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RoomSimulationContext;
import com.badlogic.gdx.math.Rectangle;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.NYAM_BASE_MOVE_TILES_PER_SECOND;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.NYAM_CROUCH_WALK_FACTOR;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.NYAM_EDGE_JUMP_BUFFER_SECONDS;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.NYAM_EDGE_JUMP_COYOTE_SECONDS;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.NYAM_EDGE_TAKEOFF_MIN_TILES_PER_SECOND;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.NYAM_GROUND_JUMP_APEX_TILES;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.NYAM_LOGICAL_HEIGHT;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.NYAM_REBOUND_JUMP_APEX_TILES;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.ROOM_RUNTIME_GRAVITY;

/** Owns Nyam’s posture, ground jump and one new-press air jump near room supports. */
public final class PlayerMotor implements Rebound {
    enum ReboundKind { SIDE, TOP, BOTTOM }

    record ReboundPose(ReboundKind kind, DirectionType supportDirection) { }

    private static final float GROUND_JUMP_SPEED =
            (float) Math.sqrt(2 * ROOM_RUNTIME_GRAVITY * NYAM_GROUND_JUMP_APEX_TILES);
    private static final float REBOUND_JUMP_SPEED =
            (float) Math.sqrt(2 * ROOM_RUNTIME_GRAVITY * NYAM_REBOUND_JUMP_APEX_TILES);

    private final MediaManager media;
    private int edgeTakeoffDirection;
    private boolean jumpHeld, airJumpReady;
    private boolean crouched;
    private RoomLedge reboundSlabEdge;
    private ReboundPose reboundPose;
    private RoomInstance edgeJumpRoom;
    private RoomInstance.AirJumpSupport recentEdgeSupport;
    private float edgeJumpBuffer, edgeJumpCoyote;
    private boolean dropJumpHeld;

    PlayerMotor(MediaManager media) {
        this.media = media;
    }

    boolean isCrouched() { return crouched; }

    ReboundPose getReboundPose() { return reboundPose; }

    @Override public boolean canRebound(Actor actor) {
        return !actor.getComponent(PlayerComponent.class).isDefeated()
                && !crouched;
    }

    @Override public void rebound(Actor actor) {
        edgeTakeoffDirection = 0;
        reboundSlabEdge = null;
        reboundPose = new ReboundPose(ReboundKind.BOTTOM, null);
        actor.getMotion().droppedPlatformTop = Float.NaN;
        clearEdgeJumpWindow();
        jump(actor.getMotion(), REBOUND_JUMP_SPEED);
        airJumpReady = true;
    }

    @Override public void update(float deltaTime, Actor actor) {
        if (actor.getComponent(PlayerComponent.class).isDefeated()) return;
        Intent intent = actor.getIntentComponent().getIntent();
        int horizontalDirection = (int) Math.signum(intent.horizontal);
        Motion motion = actor.getMotion();
        RoomInstance room = RoomSimulationContext.currentRoom();
        boolean grounded = motion.grounded;
        if (edgeJumpRoom != room || grounded) {
            edgeTakeoffDirection = 0;
            clearEdgeJumpWindow();
            reboundPose = null;
        }
        edgeJumpRoom = room;
        if (grounded) airJumpReady = true;
        if (!intent.jump) dropJumpHeld = false;
        updatePosture(actor, motion.grounded && intent.crouch && !intent.jump);
        if (intent.crouch && intent.jump && !jumpHeld && actor.tryDropThroughPlatform()) {
            dropJumpHeld = true;
            reboundSlabEdge = null;
            airJumpReady = false;
        } else if (!crouched && intent.jump && !dropJumpHeld) {
            if (motion.grounded) {
                reboundSlabEdge = null;
                if (!jumpHeld && horizontalDirection != 0
                        && isOnTakeoffEdge(actor.getCollision().bounds, horizontalDirection, room.getTileSize())) {
                    edgeTakeoffDirection = horizontalDirection;
                }
                jump(motion, GROUND_JUMP_SPEED);
            }
        }
        if (!grounded && !crouched && airJumpReady && !dropJumpHeld) {
            updateEdgeJump(deltaTime, room, actor, intent);
        }

        if (horizontalDirection != edgeTakeoffDirection) edgeTakeoffDirection = 0;
        float speed = NYAM_BASE_MOVE_TILES_PER_SECOND
                * actor.getComponent(PlayerComponent.class).getStat(Stat.SPEED);
        if (crouched) speed *= NYAM_CROUCH_WALK_FACTOR;
        if (edgeTakeoffDirection != 0) speed = Math.max(speed, NYAM_EDGE_TAKEOFF_MIN_TILES_PER_SECOND);
        motion.setMovementX(intent.horizontal * speed * room.getTileSize());
        jumpHeld = intent.jump;
    }

    private boolean isOnTakeoffEdge(Rectangle body, int horizontal, int tileSize) {
        float centerX = body.x + body.width / 2f;
        RoomPlatformMap.Span support = RoomSimulationContext.currentPlatforms()
                .spanAt(RoomPlatformMap.Profile.HEIGHT_1, centerX, body.y);
        if (support == null) return false;
        if (horizontal > 0) {
            return support.rightEnd() == RoomPlatformMap.End.EDGE && centerX >= support.right() - tileSize;
        }
        return support.leftEnd() == RoomPlatformMap.End.EDGE && centerX < support.left() + tileSize;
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
            edgeTakeoffDirection = 0;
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

    public float limitSlabReboundX(Rectangle bounds, float dx, float verticalSpeed) {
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

    private void updatePosture(Actor actor, boolean wantsCrouch) {
        if (!actor.getCollision().active) return;

        if (wantsCrouch == crouched) return;
        if (!wantsCrouch) {
            Rectangle body = actor.getCollision().bounds;
            if (!TerrainQueries.isAreaClear(RoomSimulationContext.currentTerrain(),
                    body.x, body.y + body.height, body.width, NYAM_LOGICAL_HEIGHT - body.height)) return;
        }

        crouched = wantsCrouch;
        actor.getTransform().size.y = crouched ? NYAM_LOGICAL_HEIGHT / 2 : NYAM_LOGICAL_HEIGHT;
        actor.syncCollisionBounds();
    }

    private void jump(Motion motion, float speed) {
        motion.velocity.y = speed;
        motion.inertia.y = 0;
        motion.grounded = false;
        media.playSound(MediaManager.SOUND_JUMP);
    }
}
