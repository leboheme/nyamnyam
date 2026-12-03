package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.badlogic.gdx.math.Vector2;

/** Motion data for a JSON runtime object; physics systems own its integration. */
public final class RuntimeMotion {
    public final Vector2 velocity = new Vector2();
    public final Vector2 acceleration = new Vector2();
    public final Vector2 inertia = new Vector2();
    public boolean affectedByGravity;
    public boolean grounded;

    public void clear() {
        velocity.setZero();
        acceleration.setZero();
        inertia.setZero();
        grounded = false;
    }
}
