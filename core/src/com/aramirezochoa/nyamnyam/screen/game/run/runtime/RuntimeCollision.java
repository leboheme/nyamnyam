package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.aramirezochoa.nyamnyam.screen.game.room.RoomMaterial;
import com.badlogic.gdx.math.Rectangle;

/** Collision participation for a runtime actor. */
public final class RuntimeCollision {
    public final Rectangle bounds = new Rectangle();
    public RoomMaterial material = RoomMaterial.DEFAULT;
    public CollisionLayer layer = CollisionLayer.NONE;
    public boolean active = true;
    boolean displaceable;
    boolean terrainOnly;

    public boolean participatesInActorContacts() {
        return active && !terrainOnly;
    }

    public RuntimeCollision update(RuntimeTransform transform) {
        bounds.set(transform.position.x, transform.position.y, transform.size.x, transform.size.y);
        return this;
    }
}
