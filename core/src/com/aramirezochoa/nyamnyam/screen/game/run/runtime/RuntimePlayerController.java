package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorController;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.DirectionType;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.PlayerInput;

/** Copies sampled player controls into the actor's current-frame intention. */
public final class RuntimePlayerController implements ActorController<RuntimeActor> {
    private final RuntimePlayerBiteController bite;
    private RuntimeIntent intent;

    RuntimePlayerController(RuntimePlayerBiteController bite) {
        this.bite = bite;
    }

    @Override public void init(RuntimeActor actor) {
        intent = actor.getIntentComponent().getIntent();
        intent.facing = DirectionType.RIGHT;
    }

    @Override public void update(float deltaTime) {
        PlayerInput input = RuntimeExecutionContext.currentPlayerInput();
        intent.horizontal = (input.right ? 1 : 0) - (input.left ? 1 : 0);
        intent.jump = input.jump;
        intent.crouch = input.crouch;
        if (bite.updateInput(deltaTime, intent, input)) return;
        if (input.shotDirection != null) {
            intent.facing = input.shotDirection;
        } else if (intent.horizontal != 0) {
            intent.facing = intent.horizontal > 0 ? DirectionType.RIGHT : DirectionType.LEFT;
        }
    }
}
