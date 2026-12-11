package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorController;

/** Optional decision component for a runtime actor. */
public final class ActorBehaviorComponent implements ActorComponent {
    private final ActorController<Actor> controller;

    private ActorBehaviorComponent(ActorController<Actor> controller) {
        this.controller = controller;
    }

    public static void attach(Actor actor, ActorController<Actor> controller) {
        actor.addComponent(new ActorBehaviorComponent(controller));
        controller.init(actor);
    }

    @Override public void update(float deltaTime, Actor actor) { controller.update(deltaTime); }
    public ActorController<Actor> getController() { return controller; }
}
