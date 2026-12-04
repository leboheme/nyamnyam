package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorController;

/** Optional decision component for a runtime actor. */
public final class RuntimeActorBehavior implements RuntimeComponent {
    private final ActorController<RuntimeActor> controller;

    private RuntimeActorBehavior(ActorController<RuntimeActor> controller) {
        this.controller = controller;
    }

    public static void attach(RuntimeActor actor, ActorController<RuntimeActor> controller) {
        actor.addComponent(new RuntimeActorBehavior(controller));
        controller.init(actor);
    }

    @Override public void update(float deltaTime, RuntimeActor actor) { controller.update(deltaTime); }
    public ActorController<RuntimeActor> getController() { return controller; }
}
