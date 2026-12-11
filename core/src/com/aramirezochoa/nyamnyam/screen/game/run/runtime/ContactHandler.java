package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.badlogic.gdx.math.Rectangle;

/** Optional actor-owned response to a physical contact selected by the world physics. */
public interface ContactHandler extends ActorComponent {
    /** Supplies the other actor's swept contact box, or declines the contact. */
    default boolean copyOtherContactBounds(Actor other, Rectangle before, Rectangle now) {
        before.set(other.getPreviousCollisionBounds());
        now.set(other.getCollision().bounds);
        return true;
    }

    /** Reports contact with another actor, including whether it rebounded from this actor. */
    void onContact(Actor actor, Actor other, boolean otherRebounded);
}
