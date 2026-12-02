package com.aramirezochoa.nyamnyam.screen.game.run.actor;

/** Input intent sampled for one JSON gameplay frame. */
public final class PlayerInput {
    public boolean left;
    public boolean right;
    public boolean jump;
    public boolean action;

    public void clear() {
        left = right = jump = action = false;
    }
}
