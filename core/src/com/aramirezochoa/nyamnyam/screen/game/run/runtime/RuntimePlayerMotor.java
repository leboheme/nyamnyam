package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.aramirezochoa.nyamnyam.Constant;
import com.aramirezochoa.nyamnyam.media.MediaManager;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.DOUBLE_JUMP_FACTOR;

/** Player locomotion: held ground jump and one new-press air jump near room supports. */
public final class RuntimePlayerMotor implements RuntimeRebound {
    private final MediaManager media;
    private boolean jumpHeld, airJumpReady;

    RuntimePlayerMotor(MediaManager media) { this.media = media; }

    @Override public boolean canRebound(RuntimeActor actor) {
        return !actor.getComponent(RuntimePlayerComponent.class).isDefeated();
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
        motion.setMovementX(intent.horizontal * Constant.AVATAR_WALK_VELOCITY);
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

    private void jump(RuntimeMotion motion, float speed) {
        motion.velocity.y = speed;
        motion.inertia.y = 0;
        motion.grounded = false;
        media.playSound(MediaManager.SOUND_JUMP);
    }
}
