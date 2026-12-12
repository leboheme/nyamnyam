package com.aramirezochoa.nyamnyam.screen.game.run.runtime.player;

import com.aramirezochoa.nyamnyam.media.MediaManager;
import com.aramirezochoa.nyamnyam.screen.game.run.ActiveCooldown;
import com.aramirezochoa.nyamnyam.screen.game.run.CharacterStats.Stat;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.DirectionType;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.PlayerInput;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Actor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.ActorComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.AttackComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.CombatShape;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.CombatSystem;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RoomSimulationContext;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.WearReceiver;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.bubble.BubbleComponent;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.math.Rectangle;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.*;

public final class PlayerBiteController implements ActorComponent {
    private final Actor player;
    private final AttackComponent attack;
    private CombatShape gestureShape;
    private float gestureShapeRange;
    private DirectionType attackFacing;
    private DirectionType gestureFacing;
    private enum PendingAttack { NONE, BITE, SHOT }

    private final PlayerFireController fire;
    private PendingAttack pending = PendingAttack.NONE;
    private float gestureRemaining;
    private final ActiveCooldown activeCooldown;
    private float biteCooldown;
    private float recoveryRemaining;
    private float recoveryDuration;

    PlayerBiteController(Actor player, TextureAtlas atlas, MediaManager media,
                                ActiveCooldown activeCooldown) {
        this.player = player;
        this.activeCooldown = activeCooldown;
        fire = new PlayerFireController(atlas, media);
        attack = player.addComponent(new AttackComponent());
    }

    void updateInput(float deltaTime, DirectionType facing, PlayerInput input) {
        recoveryRemaining = Math.max(0, recoveryRemaining - deltaTime);
        biteCooldown = Math.max(0, biteCooldown - deltaTime);
        activeCooldown.advance(deltaTime);
        gestureRemaining = Math.max(0, gestureRemaining - deltaTime);
        pending = PendingAttack.NONE;
        if (!player.getCollision().active || player.getComponent(PlayerComponent.class).isDefeated()) {
            gestureRemaining = 0;
            attack.close();
            return;
        }

        if (input.activePressed && activeCooldown.isReady()) {
            pending = PendingAttack.SHOT;
        } else if (biteCooldown == 0 && recoveryRemaining == 0
                && (input.action || input.meleeDirection != null)) {
            pending = PendingAttack.BITE;
        }
        if (pending != PendingAttack.NONE) attackFacing = facing;
    }

    float recoveryProgress() { return recoveryDuration > 0 ? recoveryRemaining / recoveryDuration : 0; }

    float activeCooldownProgress() { return activeCooldown.progress(); }

    public void resolvePendingAttack() {
        PendingAttack action = pending;
        pending = PendingAttack.NONE;
        if (!player.getCollision().active || player.getComponent(PlayerComponent.class).isDefeated()) return;

        if (action == PendingAttack.NONE) {
            if (gestureRemaining > NYAM_BITE_PUFF_SECONDS) {
                RoomSimulationContext.currentCombat().resolveAttack(player, attack);
            } else {
                attack.close();
            }
            return;
        }

        PlayerComponent playerState = player.getComponent(PlayerComponent.class);
        float range = playerState.getStat(Stat.RANGE);
        float damage = playerState.getStat(Stat.DAMAGE);
        if (action == PendingAttack.SHOT) {
            float power = playerState.getStat(Stat.POWER);
            float shotRange = NYAM_BEAM_MIN_RANGE_TILES + range;
            float shotSpeed = NYAM_BEAM_BASE_SPEED * (1f + NYAM_BEAM_POWER_SPEED_FACTOR
                    * (power - NYAM_BEAM_POWER_REFERENCE));
            fire.fire(player, attackFacing, shotRange, damage, shotSpeed);
            float cooldown = ACTIVE_COOLDOWN_MIN_SECONDS
                    + (ACTIVE_COOLDOWN_REFERENCE_SECONDS - ACTIVE_COOLDOWN_MIN_SECONDS)
                    / (float) Math.pow(playerState.getStat(Stat.CADENCE), ACTIVE_COOLDOWN_CADENCE_EXPONENT);
            activeCooldown.start(cooldown);
            gestureRemaining = 0;
            attack.close();
            recoveryDuration = NYAM_SHOT_RECOVERY_REFERENCE_SECONDS / (1f + NYAM_RECOVERY_POWER_FACTOR * power);
            recoveryRemaining = recoveryDuration;
            return;
        }

        if (gestureShape == null || gestureShapeRange != range) {
            float reach = NYAM_BITE_REACH_REFERENCE_TILES * (1f + (range - NYAM_BITE_RANGE_REFERENCE)
                    / (range + NYAM_BITE_RANGE_SCALE));
            gestureShape = CombatShape.relativeRectangle(
                    new Rectangle(1f, 0f, reach / NYAM_LOGICAL_WIDTH, 1f), 0f);
            gestureShapeRange = range;
        }
        gestureFacing = attackFacing;
        CombatSystem combat = RoomSimulationContext.currentCombat();
        attack.activate(gestureShape, gestureFacing, target -> target.getComponent(WearReceiver.class) != null
                        || target.getComponent(BubbleComponent.class) != null,
                1, (source, target) -> applyBite(source, target, damage));
        combat.resolveAttack(player, attack);

        gestureRemaining = NYAM_BITE_ACTIVE_SECONDS + NYAM_BITE_PUFF_SECONDS;
        biteCooldown = 1f / playerState.getStat(Stat.CADENCE);
    }

    private boolean applyBite(Actor source, Actor target, float damage) {
        BubbleComponent bubble = target.getComponent(BubbleComponent.class);
        if (bubble != null) return bubble.requestBurst(target, source, damage);
        WearReceiver wear = target.getComponent(WearReceiver.class);
        return wear != null && wear.receiveWear(target, source, damage);
    }

    float biteActiveProgress() {
        return 1f - Math.max(0f, gestureRemaining - NYAM_BITE_PUFF_SECONDS) / NYAM_BITE_ACTIVE_SECONDS;
    }

    float bitePuffOpacity() {
        return Math.min(1f, gestureRemaining / NYAM_BITE_PUFF_SECONDS);
    }

    boolean placeBiteGesture(CombatShape.Placed output) {
        if (gestureRemaining == 0) return false;
        gestureShape.place(player, gestureFacing, output);
        return true;
    }
}
