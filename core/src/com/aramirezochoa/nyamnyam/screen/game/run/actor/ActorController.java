package com.aramirezochoa.nyamnyam.screen.game.run.actor;

/**
 * Decision source for a JSON runtime actor. Implementations may be driven by
 * player input, perception, or another simulation system.
 */
public interface ActorController<C> {
    void init(C actor);
    void update(float deltaTime);
}
