package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

/** Optional actor-owned response to a physical contact selected by the world physics. */
public interface RuntimeContactHandler extends RuntimeComponent {
    /** Reports contact with another actor, including whether it rebounded from this actor. */
    void onContact(RuntimeActor actor, RuntimeActor other, boolean otherRebounded);
}
