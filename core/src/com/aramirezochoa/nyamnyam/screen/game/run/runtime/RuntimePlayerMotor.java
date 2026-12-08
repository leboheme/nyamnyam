package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.aramirezochoa.nyamnyam.Constant;
import com.aramirezochoa.nyamnyam.media.MediaManager;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomInstance;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomLedge;
import com.aramirezochoa.nyamnyam.screen.game.room.TerrainQueries;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.DirectionType;
import com.badlogic.gdx.math.Rectangle;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.NYAM_CROUCH_WALK_FACTOR;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.NYAM_GROUND_JUMP_APEX_TILES;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.NYAM_LOGICAL_HEIGHT;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.NYAM_REBOUND_JUMP_APEX_TILES;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.ROOM_RUNTIME_GRAVITY;

/** Owns Nyam’s posture, ground jump and one new-press air jump near room supports. */
public final class RuntimePlayerMotor implements RuntimeRebound {
    private static final float GROUND_JUMP_SPEED =
            (float) Math.sqrt(2 * ROOM_RUNTIME_GRAVITY * NYAM_GROUND_JUMP_APEX_TILES);
    private static final float REBOUND_JUMP_SPEED =
            (float) Math.sqrt(2 * ROOM_RUNTIME_GRAVITY * NYAM_REBOUND_JUMP_APEX_TILES);

    private final MediaManager media;
    private boolean jumpHeld, airJumpReady;
    private boolean crouched;
    private RoomLedge reboundSlabEdge;

    RuntimePlayerMotor(MediaManager media) { this.media = media; }

    boolean isCrouched() { return crouched; }

    @Override public boolean canRebound(RuntimeActor actor) {
        return !actor.getComponent(RuntimePlayerComponent.class).isDefeated()
                && !crouched;
    }

    @Override public void rebound(RuntimeActor actor) {
        reboundSlabEdge = null;
        jump(actor.getMotion(), REBOUND_JUMP_SPEED);
        airJumpReady = true;
    }

    @Override public void update(float deltaTime, RuntimeActor actor) {
        if (actor.getComponent(RuntimePlayerComponent.class).isDefeated()) return;
        RuntimeIntent intent = actor.getIntentComponent().getIntent();
        RuntimeMotion motion = actor.getMotion();
        RuntimeTransform transform = actor.getTransform();
        updatePosture(actor, motion.grounded && intent.crouch && !intent.jump);
        if (!crouched && intent.jump) {
            if (motion.grounded) {
                reboundSlabEdge = null;
                jump(motion, GROUND_JUMP_SPEED);
                airJumpReady = true;
            } else if (!jumpHeld && airJumpReady) {
                boolean towardRight = intent.horizontal == 0 ? intent.facing == DirectionType.RIGHT
                        : intent.horizontal > 0;
                RoomInstance.AirJumpSupport support = RuntimeExecutionContext.currentRoom().findAirJumpSupport(
                        transform.position.x, transform.position.y, transform.size.x, transform.size.y, towardRight);
                if (support != null) {
                    reboundSlabEdge = support.slabEdge();
                    jump(motion, REBOUND_JUMP_SPEED);
                    airJumpReady = false;
                }
            }
        }

        float walkSpeed = Constant.AVATAR_WALK_VELOCITY * (crouched ? NYAM_CROUCH_WALK_FACTOR : 1f);
        motion.setMovementX(intent.horizontal * walkSpeed);
        jumpHeld = intent.jump;
    }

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
