package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.aramirezochoa.nyamnyam.Constant;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.DOUBLE_JUMP_FACTOR;

/** Player locomotion: held ground jump and one new-press air jump near room supports. */
public final class RuntimePlayerMotor implements RuntimeRebound {
    private boolean jumpHeld, airJumpReady;

    @Override public boolean canRebound(RuntimeActor actor) {
        return !actor.getComponent(RuntimePlayerComponent.class).isDefeated();
    }

    @Override public void rebound(RuntimeActor actor) {
        RuntimeMotion motion = actor.getMotion();
        motion.velocity.y = Constant.AVATAR_JUMP_VELOCITY;
        motion.inertia.y = 0;
        motion.grounded = false;
        airJumpReady = false;
    }

    @Override public void update(float deltaTime, RuntimeActor actor) {
        if (actor.getComponent(RuntimePlayerComponent.class).isDefeated()) return;
        RuntimeIntent intent = actor.getIntentComponent().getIntent();
        RuntimeMotion motion = actor.getMotion();
        RuntimeTransform transform = actor.getTransform();
        motion.setMovementX(intent.horizontal * Constant.AVATAR_WALK_VELOCITY);
        if (intent.jump && motion.grounded) {
            motion.velocity.y = Constant.AVATAR_JUMP_VELOCITY;
            motion.inertia.y = 0;
            motion.grounded = false;
            airJumpReady = true;
        } else if (intent.jump && !jumpHeld && airJumpReady && !motion.grounded
                && RuntimeExecutionContext.currentRoom().supportsAirJump(
                        transform.position.x, transform.position.y, transform.size.x, transform.size.y)) {
            motion.velocity.y = Constant.AVATAR_JUMP_VELOCITY * DOUBLE_JUMP_FACTOR;
            motion.inertia.y = 0;
            airJumpReady = false;
        }
        jumpHeld = intent.jump;
    }
}
