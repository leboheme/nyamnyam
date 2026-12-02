package com.aramirezochoa.nyamnyam.screen.game.run.creature;

import com.aramirezochoa.nyamnyam.screen.game.core.entity.state.avatar.AvatarState;

/** Adapter between the existing animation/state lifecycle and composed behavior. */
public final class CreatureState extends AvatarState {
    @Override public boolean update(float deltaTime) {
        ((Creature) avatar).getBehavior().update(deltaTime);
        return false;
    }

    @Override public String getCode() {
        if (avatar.velocity.y > 0) return "JUMP";
        if (avatar.velocity.y < 0) return "FALL";
        CreatureAction action = ((Creature) avatar).getBehavior().getAction();
        switch (action) {
            case ADVANCE:
            case RETREAT:
            case FLEE:
                return "WALK";
            case OBSERVE:
            case REST:
            case FATAL_PROXIMITY:
            case BURST_DELAY:
                return "STAND";
            default:
                return avatar.velocity.x != 0 ? "WALK" : "STAND";
        }
    }

    @Override public void reset() { avatar = null; }
}
