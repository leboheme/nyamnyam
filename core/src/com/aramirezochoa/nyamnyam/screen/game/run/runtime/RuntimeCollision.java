package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.aramirezochoa.nyamnyam.screen.game.core.CollisionLayer;
import com.badlogic.gdx.math.Rectangle;

/** Collision participation for a JSON runtime object. */
public final class RuntimeCollision {
    public final Rectangle bounds = new Rectangle();
    public CollisionLayer layer = CollisionLayer.NONE;
    public boolean active = true;

    public RuntimeCollision update(RuntimeTransform transform) {
        bounds.set(transform.position.x, transform.position.y, transform.size.x, transform.size.y);
        return this;
    }
}
