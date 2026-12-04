package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.aramirezochoa.nyamnyam.Constant;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.DOUBLE_JUMP_FACTOR;

/** Player locomotion: held ground jump and one new-press air jump near room supports. */
public final class RuntimePlayerMotor implements RuntimeRebound {
    private RuntimeActor actor;
    private boolean jumpHeld, airJumpReady;

    @Override public boolean canRebound() {
        return !actor.getComponent(RuntimePlayerComponent.class).isDefeated();
    }

    @Override public void rebound() {
        RuntimeMotion motion = actor.getMotion();
        motion.velocity.y = Constant.AVATAR_JUMP_VELOCITY;
        motion.inertia.y = 0;
        motion.grounded = false;
        airJumpReady = false;
    }

    @Override public void init(RuntimeActor actor) { this.actor = actor; }

    @Override public void update(float deltaTime) {
        if (actor.getComponent(RuntimePlayerComponent.class).isDefeated()) return;
        RuntimeIntent intent = actor.getIntentComponent().getIntent();
        RuntimeMotion motion = actor.getMotion();
        motion.setMovementX(intent.horizontal * Constant.AVATAR_WALK_VELOCITY);
        if (intent.jump && motion.grounded) {
            motion.velocity.y = Constant.AVATAR_JUMP_VELOCITY;
            motion.inertia.y = 0;
            motion.grounded = false;
            airJumpReady = true;
        } else if (intent.jump && !jumpHeld && airJumpReady && !motion.grounded
                && actor.world != null && actor.world.supportsAirJump(actor)) {
            motion.velocity.y = Constant.AVATAR_JUMP_VELOCITY * DOUBLE_JUMP_FACTOR;
            motion.inertia.y = 0;
            airJumpReady = false;
        }
        jumpHeld = intent.jump;
    }
}
