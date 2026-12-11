package com.aramirezochoa.nyamnyam.screen.game.run.runtime.player;

import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorController;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.DirectionType;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.PlayerInput;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Actor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Intent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RoomSimulationContext;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.NYAM_MELEE_FACING_GRACE_SECONDS;

/** Copies sampled player controls into the actor's current-frame intention. */
public final class PlayerController implements ActorController<Actor> {
    private final PlayerBiteController bite;
    private Intent intent;
    private float meleeFacingGrace;

    PlayerController(PlayerBiteController bite) {
        this.bite = bite;
    }

    @Override public void init(Actor actor) {
        intent = actor.getIntentComponent().getIntent();
        intent.facing = DirectionType.RIGHT;
    }

    @Override public void update(float deltaTime) {
        PlayerInput input = RoomSimulationContext.currentPlayerInput();
        intent.horizontal = (input.right ? 1 : 0) - (input.left ? 1 : 0);
        intent.jump = input.jump;
        intent.crouch = input.crouch;
        updateFacing(deltaTime, input);
        bite.updateInput(deltaTime, intent.facing, input);
    }

    private void updateFacing(float deltaTime, PlayerInput input) {
        if (input.meleeAimHeld) {
            meleeFacingGrace = NYAM_MELEE_FACING_GRACE_SECONDS;
            if (input.meleeDirection != null) intent.facing = input.meleeDirection;
            return;
        }
        meleeFacingGrace = Math.max(0, meleeFacingGrace - deltaTime);
        if (meleeFacingGrace == 0 && intent.horizontal != 0) {
            intent.facing = intent.horizontal > 0 ? DirectionType.RIGHT : DirectionType.LEFT;
        }
    }
}
