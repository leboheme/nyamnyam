package com.aramirezochoa.nyamnyam.screen.game.run.actor;

/** Input intent sampled for one gameplay frame. */
public final class PlayerInput {
    public boolean left;
    public boolean right;
    public boolean jump;
    public boolean crouch;
    public boolean action;
    public boolean meleeAimHeld;
    public DirectionType meleeDirection;
    public boolean activePressed;

    public void clear() {
        left = right = jump = crouch = action = false;
        meleeAimHeld = false;
        meleeDirection = null;
        activePressed = false;
    }
}
