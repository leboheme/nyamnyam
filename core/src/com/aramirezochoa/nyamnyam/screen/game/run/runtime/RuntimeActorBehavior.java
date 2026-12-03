package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorController;

/** Optional decision component for a runtime actor. */
public final class RuntimeActorBehavior implements RuntimeComponent {
    private final ActorController<RuntimeActor> controller;

    public RuntimeActorBehavior(ActorController<RuntimeActor> controller) {
        this.controller = controller;
    }

    @Override public void init(RuntimeActor actor) { controller.init(actor); }
    @Override public void update(float deltaTime) { controller.update(deltaTime); }
    public ActorController<RuntimeActor> getController() { return controller; }
}
