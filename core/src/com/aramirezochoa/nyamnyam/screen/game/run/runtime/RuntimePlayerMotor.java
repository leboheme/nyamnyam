package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.aramirezochoa.nyamnyam.Constant;
import com.aramirezochoa.nyamnyam.media.MediaManager;
import com.aramirezochoa.nyamnyam.screen.game.room.TerrainQueries;
import com.badlogic.gdx.math.Rectangle;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.DOUBLE_JUMP_FACTOR;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.NYAM_CROUCH_WALK_FACTOR;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.NYAM_LOGICAL_HEIGHT;

/** Owns Nyam’s posture, ground jump and one new-press air jump near room supports. */
public final class RuntimePlayerMotor implements RuntimeRebound {
    private final MediaManager media;
    private boolean jumpHeld, airJumpReady;
    private boolean crouched;

    RuntimePlayerMotor(MediaManager media) { this.media = media; }

    boolean isCrouched() { return crouched; }

    @Override public boolean canRebound(RuntimeActor actor) {
        return !actor.getComponent(RuntimePlayerComponent.class).isDefeated()
                && !crouched;
    }

    @Override public void rebound(RuntimeActor actor) {
        jump(actor.getMotion(), Constant.AVATAR_JUMP_VELOCITY);
        airJumpReady = true;
    }

    @Override public void update(float deltaTime, RuntimeActor actor) {
        if (actor.getComponent(RuntimePlayerComponent.class).isDefeated()) return;
        RuntimeIntent intent = actor.getIntentComponent().getIntent();
        RuntimeMotion motion = actor.getMotion();
        RuntimeTransform transform = actor.getTransform();
        updatePosture(actor, intent);
        float walkSpeed = Constant.AVATAR_WALK_VELOCITY * (crouched ? NYAM_CROUCH_WALK_FACTOR : 1f);
        motion.setMovementX(intent.horizontal * walkSpeed);
        if (crouched) {
            jumpHeld = intent.jump;
            return;
        }
        if (intent.jump && motion.grounded) {
            jump(motion, Constant.AVATAR_JUMP_VELOCITY);
            airJumpReady = true;
        } else if (intent.jump && !jumpHeld && airJumpReady && !motion.grounded
                && RuntimeExecutionContext.currentRoom().supportsAirJump(
                        transform.position.x, transform.position.y, transform.size.x, transform.size.y)) {
            jump(motion, Constant.AVATAR_JUMP_VELOCITY * DOUBLE_JUMP_FACTOR);
            airJumpReady = false;
        }
        jumpHeld = intent.jump;
    }

    private void updatePosture(RuntimeActor actor, RuntimeIntent intent) {
        if (!actor.getCollision().active) return;

        boolean wantsCrouch = intent.crouch && !intent.jump && actor.getMotion().grounded;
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
