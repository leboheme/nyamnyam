package com.aramirezochoa.nyamnyam.screen.game.run.actor;

/** Input intent sampled for one gameplay frame. */
public final class PlayerInput {
    public boolean left;
    public boolean right;
    public boolean jump;
    public boolean crouch;
    public boolean action;
    public boolean placeSoda;
    public boolean shotAimHeld;
    public DirectionType shotDirection;

    public void clear() {
        left = right = jump = crouch = action = placeSoda = false;
        shotAimHeld = false;
        shotDirection = null;
    }
}
