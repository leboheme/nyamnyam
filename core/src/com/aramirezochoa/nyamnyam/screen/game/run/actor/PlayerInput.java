package com.aramirezochoa.nyamnyam.screen.game.run.actor;

/** Input intent sampled for one gameplay frame. */
public final class PlayerInput {
    public boolean left;
    public boolean right;
    public boolean jump;
    public boolean crouch;
    public boolean action;
    public DirectionType meleeDirection;
    public boolean rangedHeld;
    public boolean rangedReleased;

    public void clear() {
        left = right = jump = crouch = action = false;
        meleeDirection = null;
        rangedHeld = rangedReleased = false;
    }
}
