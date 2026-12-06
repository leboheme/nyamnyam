package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.badlogic.gdx.math.Rectangle;

/** Optional actor-owned response to a physical contact selected by the world physics. */
public interface RuntimeContactHandler extends RuntimeComponent {
    /** Supplies the other actor's swept contact box, or declines the contact. */
    default boolean copyOtherContactBounds(RuntimeActor other, Rectangle before, Rectangle now) {
        before.set(other.getPreviousCollisionBounds());
        now.set(other.getCollision().bounds);
        return true;
    }

    /** Reports contact with another actor, including whether it rebounded from this actor. */
    void onContact(RuntimeActor actor, RuntimeActor other, boolean otherRebounded);
}
