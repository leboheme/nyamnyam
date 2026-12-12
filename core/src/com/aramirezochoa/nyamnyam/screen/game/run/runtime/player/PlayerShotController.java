package com.aramirezochoa.nyamnyam.screen.game.run.runtime.player;

import com.aramirezochoa.nyamnyam.media.MediaManager;
import com.aramirezochoa.nyamnyam.screen.game.run.CharacterStats.Stat;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.DirectionType;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.PlayerInput;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Actor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.ActorComponent;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.*;

public final class PlayerShotController implements ActorComponent {
    private final Actor player;
    private final PlayerFireController fire;
    private DirectionType pending;
    private float shotIntervalRemaining;

    PlayerShotController(Actor player, TextureAtlas atlas, MediaManager media) {
        this.player = player;
        fire = new PlayerFireController(atlas, media);
    }

    void updateInput(float deltaTime, DirectionType facing, PlayerInput input) {
        shotIntervalRemaining = Math.max(0, shotIntervalRemaining - deltaTime);
        pending = shotIntervalRemaining == 0 && (input.action || input.shotAimHeld) ? facing : null;
    }

    public void resolvePendingAttack() {
        DirectionType facing = pending;
        pending = null;
        PlayerComponent state = player.getComponent(PlayerComponent.class);
        if (facing == null || !player.getCollision().active || state.isDefeated()) return;

        float range = NYAM_BEAM_MIN_RANGE_METERS + state.getStat(Stat.RANGE);
        float speed = NYAM_BEAM_BASE_SPEED * (1f + NYAM_BEAM_POWER_SPEED_FACTOR
                * (state.getStat(Stat.POWER) - NYAM_BEAM_POWER_REFERENCE));
        fire.fire(player, facing, range, state.getStat(Stat.DAMAGE), speed);
        shotIntervalRemaining = 1f / state.getStat(Stat.CADENCE);
    }
}
