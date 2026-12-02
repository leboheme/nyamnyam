package com.aramirezochoa.nyamnyam.screen.game.run.actor;

import com.aramirezochoa.nyamnyam.screen.game.core.entity.avatar.main.MainAvatar;

/** Transitional JSON controller that maps input intent onto the current player body. */
public final class PlayerInputController implements ActorController<MainAvatar> {
    private final PlayerInput input = new PlayerInput();
    private MainAvatar player;

    @Override public void init(MainAvatar player) {
        this.player = player;
    }

    public PlayerInput getInput() { return input; }

    @Override public void update(float deltaTime) {
        if (player == null) return;
        if (input.left) player.left();
        if (input.right) player.right();
        if (input.jump) player.jump();
        if (input.action) player.action();
    }

    public void clearPlayer() {
        player = null;
        input.clear();
    }
}
