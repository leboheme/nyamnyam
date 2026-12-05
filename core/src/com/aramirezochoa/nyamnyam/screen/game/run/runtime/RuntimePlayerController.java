package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorController;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.PlayerInput;

/** Copies sampled player controls into the actor's current-frame intention. */
public final class RuntimePlayerController implements ActorController<RuntimeActor> {
    private final PlayerInput input;
    private RuntimeIntent intent;

    public RuntimePlayerController(PlayerInput input) { this.input = input; }

    @Override public void init(RuntimeActor actor) {
        intent = actor.getIntentComponent().getIntent();
    }

    @Override public void update(float deltaTime) {
        intent.horizontal = (input.right ? 1 : 0) - (input.left ? 1 : 0);
        intent.jump = input.jump;
        intent.crouch = input.crouch;
        intent.cancelChargePressed = input.cancelChargePressed;
        intent.action = input.action;
    }
}
