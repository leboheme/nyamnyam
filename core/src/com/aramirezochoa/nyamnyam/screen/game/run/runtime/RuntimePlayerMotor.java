package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.aramirezochoa.nyamnyam.Constant;
import com.aramirezochoa.nyamnyam.media.MediaManager;
import com.aramirezochoa.nyamnyam.screen.game.room.TerrainQueries;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.DirectionType;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.DOUBLE_JUMP_FACTOR;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.NYAM_CHARGE_WALK_FACTOR;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.NYAM_CROUCH_JUMP_FACTOR;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.NYAM_CROUCH_JUMP_CHARGE_SECONDS;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.NYAM_CROUCH_JUMP_MAX_TRAVEL_BONUS;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.NYAM_CROUCH_WALK_FACTOR;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.NYAM_LOGICAL_HEIGHT;

/** Owns Nyam’s posture, ground jump and one new-press air jump near room supports. */
public final class RuntimePlayerMotor implements RuntimeRebound {
    private final MediaManager media;
    private boolean jumpHeld, airJumpReady;
    private boolean crouched;
    private boolean chargingLunge;
    private boolean jumpCancelled;
    private float chargeSeconds;
    private float lungeVelocity;

    RuntimePlayerMotor(MediaManager media) { this.media = media; }

    boolean isCrouched() { return crouched; }
    public boolean isChargingLunge() { return chargingLunge; }

    @Override public boolean canRebound(RuntimeActor actor) {
        return !actor.getComponent(RuntimePlayerComponent.class).isDefeated()
                && !crouched;
    }

    @Override public void rebound(RuntimeActor actor) {
        lungeVelocity = 0;
        jump(actor.getMotion(), Constant.AVATAR_JUMP_VELOCITY);
        airJumpReady = true;
    }

    @Override public void update(float deltaTime, RuntimeActor actor) {
        if (actor.getComponent(RuntimePlayerComponent.class).isDefeated()) return;
        RuntimeIntent intent = actor.getIntentComponent().getIntent();
        RuntimeMotion motion = actor.getMotion();
        RuntimeTransform transform = actor.getTransform();
        if (motion.grounded || !actor.getCollision().active || motion.velocity.x == 0) lungeVelocity = 0;
        if (!motion.grounded || !actor.getCollision().active) chargingLunge = false;
        if (!intent.jump) jumpCancelled = false;
        if (chargingLunge && intent.jump && intent.cancelChargePressed) {
            chargingLunge = false;
            jumpCancelled = true;
        }
        boolean wantsJump = intent.jump && !jumpCancelled;
        if (intent.facing == null) intent.facing = DirectionType.RIGHT;
        if (!chargingLunge && lungeVelocity == 0 && intent.horizontal != 0) {
            intent.facing = intent.horizontal > 0 ? DirectionType.RIGHT : DirectionType.LEFT;
        }
        if (crouched && motion.grounded && actor.getCollision().active && wantsJump && !jumpHeld) {
            chargingLunge = true;
            chargeSeconds = 0;
        }
        if (chargingLunge && wantsJump) {
            chargeSeconds = Math.min(NYAM_CROUCH_JUMP_CHARGE_SECONDS, chargeSeconds + deltaTime);
        }

        boolean launch = chargingLunge && !intent.jump;
        boolean wantsCrouch = motion.grounded && !launch
                && (chargingLunge || (intent.crouch && !wantsJump));
        updatePosture(actor, wantsCrouch);
        if (launch) {
            chargingLunge = false;
            if (!crouched) {
                float strength = MathUtils.clamp(chargeSeconds / NYAM_CROUCH_JUMP_CHARGE_SECONDS, 0, 1);
                float direction = intent.facing == DirectionType.LEFT ? -1 : 1;
                float speedFactor = 1 + strength * NYAM_CROUCH_JUMP_MAX_TRAVEL_BONUS;
                lungeVelocity = direction * Constant.AVATAR_WALK_VELOCITY * speedFactor;
                jump(motion, Constant.AVATAR_JUMP_VELOCITY * NYAM_CROUCH_JUMP_FACTOR);
                airJumpReady = true;
            }
        } else if (!crouched && wantsJump) {
            if (motion.grounded) {
                jump(motion, Constant.AVATAR_JUMP_VELOCITY);
                airJumpReady = true;
            } else if (!jumpHeld && airJumpReady && RuntimeExecutionContext.currentRoom().supportsAirJump(
                    transform.position.x, transform.position.y, transform.size.x, transform.size.y)) {
                lungeVelocity = 0;
                jump(motion, Constant.AVATAR_JUMP_VELOCITY * DOUBLE_JUMP_FACTOR);
                airJumpReady = false;
            }
        }

        if (lungeVelocity != 0) {
            intent.facing = lungeVelocity < 0 ? DirectionType.LEFT : DirectionType.RIGHT;
            motion.setMovementX(lungeVelocity);
        } else {
            float walkSpeed = Constant.AVATAR_WALK_VELOCITY * (crouched ? NYAM_CROUCH_WALK_FACTOR : 1f);
            if (chargingLunge) walkSpeed *= NYAM_CHARGE_WALK_FACTOR;
            motion.setMovementX(intent.horizontal * walkSpeed);
        }
        jumpHeld = intent.jump;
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
