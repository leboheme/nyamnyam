package com.aramirezochoa.nyamnyam.screen.game.run;

import com.aramirezochoa.nyamnyam.media.MediaManager;
import com.aramirezochoa.nyamnyam.screen.game.GameState;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeActor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimePlayerComponent;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.*;

/** JSON damage never decrements persistent lives or respawns the player. */
public class RunSurvivalService {
    private final AreaRuntime runtime;
    private final ToothHealth health;
    private float defeatElapsed;

    public RunSurvivalService(AreaRuntime runtime, ToothHealth health) {
        this.runtime = runtime;
        this.health = health;
    }

    /** Applies a deliberate attack to the current JSON player, once per protection window. */
    public boolean hit(RuntimeActor player) {
        if (player == null || !player.getLifecycle().isActive() || health.isDefeated()) return false;
        RuntimePlayerComponent component = player.getComponent(RuntimePlayerComponent.class);
        if (component == null || !component.canReceiveHit()) return false;
        health.damage(BASIC_ENEMY_DAMAGE_HALVES);
        runtime.getMediaManager().playSound(MediaManager.SOUND_NYAM_HIT);
        component.protect(PLAYER_HIT_INVULNERABILITY_SECONDS);
        if (health.isDefeated()) beginDefeat(player);
        return true;
    }

    public void beginDefeat(RuntimeActor player) {
        defeatElapsed = 0;
        player.getComponent(RuntimePlayerComponent.class).defeat();
        player.getMotion().clear();
        player.getCollision().active = false;
    }

    /** Gameplay is stopped; only the death pose and presentation effects advance. */
    public void updateDefeat(float deltaTime) {
        defeatElapsed += deltaTime;
        if (defeatElapsed >= PLAYER_DEFEAT_DELAY_SECONDS && runtime.getGameStatus().getGameState() != GameState.LOSE) {
            runtime.getGameStatus().setGameState(GameState.LOSE);
        }
    }

}
