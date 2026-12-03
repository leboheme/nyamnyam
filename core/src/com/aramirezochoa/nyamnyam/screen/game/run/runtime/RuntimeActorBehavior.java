package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorController;

/** Optional decision component for a runtime actor. */
public final class RuntimeActorBehavior {
    private final ActorController<RuntimeActor> controller;

    public RuntimeActorBehavior(ActorController<RuntimeActor> controller) {
        this.controller = controller;
    }

    void init(RuntimeActor actor) { controller.init(actor); }
    void update(float deltaTime) { controller.update(deltaTime); }
    public ActorController<RuntimeActor> getController() { return controller; }
}
