package com.aramirezochoa.nyamnyam.screen.game.core;

import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.TILE_INERTIA_FRICTION;

/** Effective velocity = self movement + inertia. Terrain friction and opposing acceleration consume inertia. */
public final class BodyMotion {
    private final Vector2 inertia = new Vector2();
    private boolean contactX, contactY;
    private float stepTime;

    public void reset() {
        inertia.setZero();
        contactX = contactY = false;
        stepTime = 0;
    }

    public float getInertiaX() { return inertia.x; }
    public float getInertiaY() { return inertia.y; }

    public void setInertia(float x, float y) { inertia.set(x, y); }

    public void setMovementX(Vector2 velocity, float speed) { velocity.x = speed + inertia.x; }
    public void setMovementY(Vector2 velocity, float speed) { velocity.y = speed + inertia.y; }

    public void addImpulse(Vector2 velocity, float x, float y) {
        inertia.add(x, y);
        velocity.add(x, y);
    }

    /** Opposing vertical acceleration consumes the external impulse before accelerating self movement. */
    public void accelerateVertical(Vector2 velocity, float acceleration) {
        if (inertia.y * acceleration < 0) {
            inertia.y += Math.copySign(Math.min(Math.abs(inertia.y), Math.abs(acceleration)), acceleration);
        }
        velocity.y += acceleration;
    }

    /** A vertical impact stops both self motion and the external normal component, without terrain friction. */
    public void stopVertical(Vector2 velocity) {
        inertia.y = 0;
        velocity.y = 0;
    }

    public void inheritVelocity(Vector2 velocity) { inertia.set(velocity); }

    public void beginStep(float deltaTime) {
        contactX = contactY = false;
        stepTime = Math.max(0, deltaTime);
    }

    public void limitVertical(Vector2 velocity, float minimum, float maximum) {
        velocity.y = MathUtils.clamp(velocity.y - inertia.y, minimum, maximum) + inertia.y;
    }

    /** The collision solver has already stopped the effective normal velocity. */
    public void contactTiles(boolean horizontal, boolean vertical) {
        if (horizontal) { inertia.x = 0; contactX = true; }
        if (vertical) { inertia.y = 0; contactY = true; }
    }

    public void finishStep(Vector2 velocity) {
        float oldX = inertia.x, oldY = inertia.y;
        if (contactY) inertia.x = approachZero(inertia.x, TILE_INERTIA_FRICTION * stepTime);
        if (contactX) inertia.y = approachZero(inertia.y, TILE_INERTIA_FRICTION * stepTime);
        velocity.add(inertia.x - oldX, inertia.y - oldY);
        contactX = contactY = false;
    }

    public void removeInertia(Vector2 velocity) { velocity.sub(inertia); }
    public void restoreInertia(Vector2 velocity) { velocity.add(inertia); }

    private float approachZero(float value, float amount) {
        return Math.copySign(Math.max(0, Math.abs(value) - amount), value);
    }
}
