package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.aramirezochoa.nyamnyam.screen.game.room.RoomMaterial;
import com.aramirezochoa.nyamnyam.screen.game.room.TerrainCollisionProfile;
import com.badlogic.gdx.math.Rectangle;

/** Collision participation for a runtime actor. */
public final class ActorCollision {
    public final Rectangle bounds = new Rectangle();
    public RoomMaterial material = RoomMaterial.DEFAULT;
    public TerrainCollisionProfile terrainProfile = TerrainCollisionProfile.FACES;
    boolean recoveringTerrain;
    public CollisionLayer layer = CollisionLayer.NONE;
    public boolean active = true;
    public boolean displaceable;
    public boolean terrainOnly;

    public boolean isRecoveringTerrain() { return recoveringTerrain; }

    TerrainCollisionProfile movementTerrainProfile() {
        return recoveringTerrain ? TerrainCollisionProfile.FACES : terrainProfile;
    }

    public boolean participatesInActorContacts() {
        return active && !terrainOnly;
    }

    public ActorCollision update(Transform transform) {
        bounds.set(transform.position.x, transform.position.y, transform.size.x, transform.size.y);
        return this;
    }
}
