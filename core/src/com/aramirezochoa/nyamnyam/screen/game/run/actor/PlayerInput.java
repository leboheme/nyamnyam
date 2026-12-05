package com.aramirezochoa.nyamnyam.screen.game.run.actor;

/** Input intent sampled for one gameplay frame. */
public final class PlayerInput {
    public boolean left;
    public boolean right;
    public boolean jump;
    public boolean action;
    public boolean bitePressed;

    public void clear() {
        left = right = jump = action = bitePressed = false;
    }
}
