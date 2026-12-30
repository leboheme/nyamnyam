package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.badlogic.gdx.math.Vector2;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.TILE_INERTIA_FRICTION;

/** Motion data for a runtime actor; physics systems own its integration. */
public final class Motion {
    public final Vector2 velocity = new Vector2();
    public final Vector2 acceleration = new Vector2();
    public final Vector2 inertia = new Vector2();
    public float terrainFrictionFactor = 1f;
    public float pushVelocityFactor;
    public boolean affectedByGravity;
    public boolean grounded;
    /** Upward movement was blocked during the last physics step. */
    public boolean ceiled;
    boolean groundedOnPlatform;
    public float droppedPlatformTop = Float.NaN;
    private boolean contactX, contactY;

    public void setMovementX(float speed) { velocity.x = speed + inertia.x; }

    public void inheritVelocity(float x, float y) {
        velocity.set(x, y);
        inertia.set(x, y);
    }

    public void accelerateVertical(float amount) {
        if (inertia.y * amount < 0) {
            inertia.y += Math.copySign(Math.min(Math.abs(inertia.y), Math.abs(amount)), amount);
        }
        velocity.y += amount;
    }

    public void beginStep() {
        contactX = contactY = false;
        groundedOnPlatform = false;
    }

    public void contactTiles(boolean horizontal, boolean vertical) {
        if (horizontal) { inertia.x = 0; contactX = true; }
        if (vertical) { inertia.y = 0; contactY = true; }
    }

    public void finishStep(float deltaTime) {
        float oldX = inertia.x, oldY = inertia.y;
        float friction = TILE_INERTIA_FRICTION * terrainFrictionFactor * deltaTime;
        if (contactY) inertia.x = approachZero(inertia.x, friction);
        if (contactX) inertia.y = approachZero(inertia.y, friction);
        velocity.add(inertia.x - oldX, inertia.y - oldY);
    }

    private float approachZero(float value, float amount) {
        return Math.copySign(Math.max(0, Math.abs(value) - amount), value);
    }

    public void clear() {
        velocity.setZero();
        acceleration.setZero();
        inertia.setZero();
        grounded = false;
        ceiled = false;
        groundedOnPlatform = false;
        droppedPlatformTop = Float.NaN;
        contactX = contactY = false;
    }
}
