package com.aramirezochoa.nyamnyam.screen.game.run.runtime.player;

import com.aramirezochoa.nyamnyam.media.MediaManager;
import com.aramirezochoa.nyamnyam.screen.game.run.CharacterStats.Stat;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.DirectionType;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.PlayerInput;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.ShotDirection;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Actor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.ActorComponent;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.*;

public final class PlayerShotController implements ActorComponent {
    private final Actor player;
    private final PlayerFireController fire;
    private ShotDirection pending;
    private ShotDirection lastAim = ShotDirection.RIGHT;
    private float shotIntervalRemaining;
    private float aimGraceRemaining;
    private boolean aimWasHeld, bufferedAim;

    PlayerShotController(Actor player, TextureAtlas atlas, MediaManager media) {
        this.player = player;
        fire = new PlayerFireController(atlas, media);
    }

    void updateInput(float deltaTime, DirectionType facing, PlayerInput input) {
        shotIntervalRemaining = Math.max(0, shotIntervalRemaining - deltaTime);
        if (input.shotDirection != null) lastAim = input.shotDirection;
        if (input.shotAimHeld && !aimWasHeld && shotIntervalRemaining == 0) {
            bufferedAim = true;
            aimGraceRemaining = NYAM_SHOT_DIAGONAL_GRACE_SECONDS;
        }
        aimWasHeld = input.shotAimHeld;
        if (bufferedAim) {
            aimGraceRemaining = Math.max(0, aimGraceRemaining - deltaTime);
            if (lastAim.x != 0 && lastAim.y != 0) aimGraceRemaining = 0;
        }
        ShotDirection direction = input.shotAimHeld ? lastAim
                : facing == DirectionType.LEFT ? ShotDirection.LEFT : ShotDirection.RIGHT;
        if (bufferedAim) direction = lastAim;
        boolean readyAim = bufferedAim ? aimGraceRemaining == 0 : input.shotAimHeld;
        pending = shotIntervalRemaining == 0 && (input.action || readyAim) ? direction : null;
        if (pending != null) bufferedAim = false;
    }

    public void resolvePendingAttack() {
        ShotDirection direction = pending;
        pending = null;
        PlayerComponent state = player.getComponent(PlayerComponent.class);
        if (direction == null || !player.getCollision().active || state.isDefeated()) return;

        float range = NYAM_BEAM_MIN_RANGE_METERS + state.getStat(Stat.RANGE);
        float speed = NYAM_BEAM_BASE_SPEED * (1f + NYAM_BEAM_POWER_SPEED_FACTOR
                * (state.getStat(Stat.POWER) - NYAM_BEAM_POWER_REFERENCE));
        fire.fire(player, direction, range, state.getStat(Stat.DAMAGE), speed, state.getStat(Stat.SIZE));
        shotIntervalRemaining = 1f / state.getStat(Stat.CADENCE);
    }
}
