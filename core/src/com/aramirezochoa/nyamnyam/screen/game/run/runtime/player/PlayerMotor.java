package com.aramirezochoa.nyamnyam.screen.game.run.runtime.player;

import com.aramirezochoa.nyamnyam.media.MediaManager;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomInstance;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomLedge;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomLowGapEdge;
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
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.NYAM_GROUND_ACCELERATION_SECONDS;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.NYAM_GROUND_BRAKING_SECONDS;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.NYAM_GROUND_JUMP_APEX_TILES;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.NYAM_LOGICAL_HEIGHT;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.NYAM_REBOUND_JUMP_APEX_TILES;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.ROOM_RUNTIME_GRAVITY;

/** Owns Nyam’s movement, posture and jumps. */
public final class PlayerMotor implements Rebound {
    enum ReboundKind { SIDE, TOP, BOTTOM }
    private enum LowGapPhase { ALIGN, ENTER }

    record ReboundPose(ReboundKind kind, DirectionType supportDirection) { }

    private static final float GROUND_JUMP_SPEED =
            (float) Math.sqrt(2 * ROOM_RUNTIME_GRAVITY * NYAM_GROUND_JUMP_APEX_TILES);
    private static final float REBOUND_JUMP_SPEED =
            (float) Math.sqrt(2 * ROOM_RUNTIME_GRAVITY * NYAM_REBOUND_JUMP_APEX_TILES);
    private static final float LOW_GAP_ALIGN_SPEED = 5f;
    private static final float LOW_GAP_ENTRY_SPEED = 3.5f;
    private static final float LOW_GAP_STRIP_WIDTH = 0.1f;
    private static final float LOW_GAP_EDGE_OFFSET = 0.01f;
    private static final float LOW_GAP_ENTRY_INSET = 0.0625f;
    private static final float LOW_GAP_MAX_SECONDS = 1.2f;

    private final MediaManager media;
    private int edgeTakeoffDirection;
    private boolean jumpHeld, airJumpReady;
    private boolean crouched;
    private RoomLedge reboundSlabEdge;
    private ReboundPose reboundPose;
    private RoomInstance edgeJumpRoom;
    private RoomInstance.AirJumpSupport recentEdgeSupport;
    private RoomLowGapEdge recentLowGapEdge;
    private float edgeJumpBuffer, edgeJumpCoyote;
    private float lowGapCoyote;
    private boolean dropJumpHeld;
    private RoomLowGapEdge lowGapEdge;
    private LowGapPhase lowGapPhase;
    private float lowGapTargetX, lowGapTargetY, lowGapElapsed;

    PlayerMotor(MediaManager media) {
        this.media = media;
    }

    boolean isCrouched() { return crouched; }

    boolean isEnteringLowGap() { return lowGapPhase == LowGapPhase.ENTER; }

    ReboundPose getReboundPose() { return reboundPose; }

    @Override public boolean canRebound(Actor actor) {
        return !actor.getComponent(PlayerComponent.class).isDefeated()
                && !crouched && lowGapEdge == null;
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
        if (actor.getComponent(PlayerComponent.class).isDefeated()) {
            if (lowGapEdge != null) finishLowGapEntry(actor);
            return;
        }
        Intent intent = actor.getIntentComponent().getIntent();
        int horizontalDirection = (int) Math.signum(intent.horizontal);
        Motion motion = actor.getMotion();
        RoomInstance room = RoomSimulationContext.currentRoom();
        if (lowGapEdge != null) {
            if (edgeJumpRoom != room || !actor.getCollision().active) finishLowGapEntry(actor);
            else {
                updateLowGapEntry(deltaTime, actor);
                jumpHeld = intent.jump;
                return;
            }
        }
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
            if (lowGapEdge != null) {
                updateLowGapEntry(deltaTime, actor);
                jumpHeld = intent.jump;
                return;
            }
        }

        if (horizontalDirection != edgeTakeoffDirection) edgeTakeoffDirection = 0;
        float speed = NYAM_BASE_MOVE_TILES_PER_SECOND
                * actor.getComponent(PlayerComponent.class).getStat(Stat.SPEED);
        if (crouched) speed *= NYAM_CROUCH_WALK_FACTOR;
        if (edgeTakeoffDirection != 0) speed = Math.max(speed, NYAM_EDGE_TAKEOFF_MIN_TILES_PER_SECOND);
        float maxMovement = speed * room.getTileSize();
        float targetMovement = intent.horizontal * maxMovement;
        if (motion.grounded) {
            float currentMovement = motion.velocity.x - motion.inertia.x;
            targetMovement = approachGroundMovement(currentMovement, targetMovement, maxMovement, deltaTime);
        }
        motion.setMovementX(targetMovement);
        jumpHeld = intent.jump;
    }

    private float approachGroundMovement(float current, float target, float maxMovement, float deltaTime) {
        float braking = maxMovement / NYAM_GROUND_BRAKING_SECONDS;
        if (current * target < 0f) {
            float timeToStop = Math.abs(current) / braking;
            if (deltaTime <= timeToStop) {
                return current - Math.copySign(braking * deltaTime, current);
            }
            deltaTime -= timeToStop;
            current = 0f;
        }
        float rate = Math.abs(target) < Math.abs(current)
                ? braking : maxMovement / NYAM_GROUND_ACCELERATION_SECONDS;
        float difference = target - current;
        return current + Math.copySign(Math.min(Math.abs(difference), rate * deltaTime), difference);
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
        lowGapCoyote -= deltaTime;
        if (intent.jump && !jumpHeld) edgeJumpBuffer = NYAM_EDGE_JUMP_BUFFER_SECONDS;

        Rectangle body = actor.getCollision().bounds;
        boolean towardRight = intent.horizontal == 0 ? intent.facing == DirectionType.RIGHT : intent.horizontal > 0;
        RoomLowGapEdge lowEdge = findLowGapEdge(room, body, towardRight);
        if (lowEdge != null) {
            recentLowGapEdge = lowEdge;
            lowGapCoyote = NYAM_EDGE_JUMP_COYOTE_SECONDS;
        } else if (lowGapCoyote > 0) {
            lowEdge = recentLowGapEdge;
        }
        if (edgeJumpBuffer > 0 && lowEdge != null && beginLowGapEntry(actor, room, lowEdge)) return;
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

    private RoomLowGapEdge findLowGapEdge(RoomInstance room, Rectangle body, boolean towardRight) {
        float tile = room.getTileSize();
        float sideWidth = body.width * 0.35f;
        float stripWidth = tile * LOW_GAP_STRIP_WIDTH;
        int firstCol = Math.max(0, (int) Math.floor((body.x - tile) / tile) - 1);
        int lastCol = Math.min(room.getWidth() - 1,
                (int) Math.floor((body.x + body.width + tile) / tile) - 1);
        for (int row = 0; row < room.getHeight(); row++) {
            for (int col = firstCol; col <= lastCol; col++) {
                for (RoomLowGapEdge edge : room.getLowGapEdgesAt(col, row)) {
                    float lip = edge.lipX();
                    boolean touches = edge.side() == RoomLowGapEdge.Side.LEFT
                            ? towardRight && body.x + body.width >= lip - stripWidth
                                    && body.x + body.width - sideWidth <= lip
                            : !towardRight && body.x <= lip + stripWidth
                                    && body.x + sideWidth >= lip;
                    if (touches && body.y < edge.supportY() + tile / 2f
                            && body.y + body.height > edge.supportY() - tile / 2f) return edge;
                }
            }
        }
        return null;
    }

    private boolean beginLowGapEntry(Actor actor, RoomInstance room, RoomLowGapEdge edge) {
        Rectangle body = actor.getCollision().bounds;
        float tile = room.getTileSize();
        float direction = edge.side() == RoomLowGapEdge.Side.LEFT ? 1f : -1f;
        float alignX = direction > 0 ? edge.lipX() - body.width - tile * LOW_GAP_ENTRY_INSET
                : edge.lipX() + tile * LOW_GAP_ENTRY_INSET;
        float alignY = edge.supportY() + tile * LOW_GAP_EDGE_OFFSET;
        float enterX = direction > 0 ? edge.lipX() + tile * LOW_GAP_ENTRY_INSET
                : edge.lipX() - body.width - tile * LOW_GAP_ENTRY_INSET;
        if (!TerrainQueries.isAreaClear(RoomSimulationContext.currentTerrain(),
                alignX, alignY, body.width, NYAM_LOGICAL_HEIGHT)
                || !TerrainQueries.isAreaClear(RoomSimulationContext.currentTerrain(),
                enterX, alignY, body.width, NYAM_LOGICAL_HEIGHT / 2f)) return false;

        lowGapEdge = edge;
        lowGapPhase = LowGapPhase.ALIGN;
        lowGapTargetX = alignX;
        lowGapTargetY = alignY;
        lowGapElapsed = 0;
        edgeTakeoffDirection = 0;
        reboundSlabEdge = null;
        reboundPose = new ReboundPose(ReboundKind.SIDE,
                direction > 0 ? DirectionType.RIGHT : DirectionType.LEFT);
        airJumpReady = false;
        dropJumpHeld = true;
        clearEdgeJumpWindow();
        Motion motion = actor.getMotion();
        motion.velocity.setZero();
        motion.inertia.setZero();
        motion.affectedByGravity = false;
        motion.grounded = false;
        media.playSound(MediaManager.SOUND_JUMP);
        return true;
    }

    private void updateLowGapEntry(float deltaTime, Actor actor) {
        Motion motion = actor.getMotion();
        if (deltaTime <= 0) return;
        lowGapElapsed += deltaTime;
        if (lowGapElapsed > LOW_GAP_MAX_SECONDS) {
            finishLowGapEntry(actor);
            return;
        }
        Rectangle body = actor.getCollision().bounds;
        float dx = lowGapTargetX - body.x, dy = lowGapTargetY - body.y;
        float distance = (float) Math.sqrt(dx * dx + dy * dy);
        float tile = RoomSimulationContext.currentRoom().getTileSize();
        if (distance <= tile * LOW_GAP_EDGE_OFFSET) {
            if (lowGapPhase == LowGapPhase.ALIGN) {
                updatePosture(actor, true);
                lowGapPhase = LowGapPhase.ENTER;
                float inset = tile * LOW_GAP_ENTRY_INSET;
                lowGapTargetX = lowGapEdge.side() == RoomLowGapEdge.Side.LEFT
                        ? lowGapEdge.lipX() + inset : lowGapEdge.lipX() - body.width - inset;
            } else {
                finishLowGapEntry(actor);
                return;
            }
            body = actor.getCollision().bounds;
            dx = lowGapTargetX - body.x;
            dy = lowGapTargetY - body.y;
            distance = (float) Math.sqrt(dx * dx + dy * dy);
        }
        float speed = (lowGapPhase == LowGapPhase.ALIGN ? LOW_GAP_ALIGN_SPEED : LOW_GAP_ENTRY_SPEED) * tile;
        float fraction = distance == 0 ? 0 : Math.min(1, speed * deltaTime / distance);
        motion.velocity.set(dx * fraction / deltaTime, dy * fraction / deltaTime);
    }

    private void finishLowGapEntry(Actor actor) {
        lowGapEdge = null;
        lowGapPhase = null;
        actor.getMotion().velocity.setZero();
        actor.getMotion().affectedByGravity = true;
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
        recentLowGapEdge = null;
        edgeJumpBuffer = 0;
        edgeJumpCoyote = 0;
        lowGapCoyote = 0;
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
