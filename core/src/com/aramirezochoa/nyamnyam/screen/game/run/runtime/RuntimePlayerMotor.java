package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.aramirezochoa.nyamnyam.Constant;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomInstance;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.DOUBLE_JUMP_FACTOR;

/** Player locomotion: held ground jump and one new-press air jump near room supports. */
public final class RuntimePlayerMotor implements RuntimeComponent {
    private RoomInstance room;
    private RuntimeActor actor;
    private boolean jumpHeld, airJumpReady;

    public RuntimePlayerMotor(RoomInstance room) { this.room = room; }

    public void enterRoom(RoomInstance room) { this.room = room; }

    public void rebound() {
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
                && room.supportsAirJump(actor.getTransform().position.x, actor.getTransform().position.y,
                        actor.getTransform().size.x, actor.getTransform().size.y)) {
            motion.velocity.y = Constant.AVATAR_JUMP_VELOCITY * DOUBLE_JUMP_FACTOR;
            motion.inertia.y = 0;
            airJumpReady = false;
        }
        jumpHeld = intent.jump;
    }
}
