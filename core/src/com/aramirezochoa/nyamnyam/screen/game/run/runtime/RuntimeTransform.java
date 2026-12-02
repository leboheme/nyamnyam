package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.badlogic.gdx.math.Vector2;

/** Mutable spatial data owned by a JSON runtime object. */
public final class RuntimeTransform {
    public final Vector2 position = new Vector2();
    public final Vector2 size = new Vector2();
    public float rotation;

    public RuntimeTransform set(float x, float y, float width, float height) {
        position.set(x, y);
        size.set(width, height);
        return this;
    }
}
