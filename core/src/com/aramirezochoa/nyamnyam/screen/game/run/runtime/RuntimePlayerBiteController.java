package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.aramirezochoa.nyamnyam.screen.game.run.CharacterStats;
import com.aramirezochoa.nyamnyam.screen.game.run.CharacterStats.Stat;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.DirectionType;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.PlayerInput;
import com.aramirezochoa.nyamnyam.media.MediaManager;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.*;

public final class RuntimePlayerBiteController implements RuntimeComponent {
    private final RuntimeActor player;
    private final RuntimeAttackComponent attack;
    private final CharacterStats stats;
    private CombatShape gestureShape;
    private float gestureShapeRange;
    private DirectionType facing;
    private DirectionType gestureFacing;
    private enum PendingAttack { NONE, BITE, SHOT }

    private final RuntimePlayerFireController fire;
    private PendingAttack pending = PendingAttack.NONE;
    private float gestureRemaining;
    private boolean wasHeld;
    private float heldSeconds;
    private float fullChargeSeconds;
    private float cooldown;
    private float recoveryRemaining;
    private float recoveryDuration;
    private float pendingShotCharge;

    RuntimePlayerBiteController(RuntimeActor player, TextureAtlas atlas, MediaManager media, CharacterStats stats) {
        this.player = player;
        this.stats = stats;
        fire = new RuntimePlayerFireController(atlas, media);
        attack = player.addComponent(new RuntimeAttackComponent());
    }

    boolean updateInput(float deltaTime, RuntimeIntent intent, PlayerInput input) {
        recoveryRemaining = Math.max(0, recoveryRemaining - deltaTime);
        cooldown = Math.max(0, cooldown - deltaTime);
        gestureRemaining = Math.max(0, gestureRemaining - deltaTime);
        boolean held = input.action || input.shotDirection != null;
        pending = PendingAttack.NONE;
        if (!player.getCollision().active || player.getComponent(RuntimePlayerComponent.class).isDefeated()) {
            wasHeld = false;
            heldSeconds = 0;
            gestureRemaining = 0;
            return false;
        }
        if (held) {
            if (!wasHeld) {
                if (gestureRemaining == 0) {
                    facing = input.shotDirection == null ? intent.facing : input.shotDirection;
                }
                float capacity = (ATTACK_FULL_CHARGE_REFERENCE_SECONDS - NYAM_BITE_TAP_SECONDS)
                        / (float) Math.pow(stats.get(Stat.CADENCE), ATTACK_CHARGE_CADENCE_EXPONENT);
                fullChargeSeconds = NYAM_BITE_TAP_SECONDS + capacity;
            }
            heldSeconds += deltaTime;
        } else {
            if (wasHeld && heldSeconds > NYAM_BITE_TAP_SECONDS) {
                if (recoveryRemaining == 0) {
                    pendingShotCharge = chargeProgress();
                    pending = PendingAttack.SHOT;
                }
            } else if (wasHeld && cooldown == 0 && recoveryRemaining == 0) {
                pending = PendingAttack.BITE;
            }
            heldSeconds = 0;
        }
        wasHeld = held;
        if (!held && pending == PendingAttack.NONE && gestureRemaining == 0) return false;
        intent.facing = facing;
        return true;
    }

    float recoveryProgress() { return recoveryDuration > 0 ? recoveryRemaining / recoveryDuration : 0; }

    float attackBarProgress() {
        if (recoveryRemaining > 0) return recoveryProgress();
        if (wasHeld && heldSeconds > NYAM_BITE_TAP_SECONDS) {
            return chargeProgress();
        }
        return 0;
    }

    private float chargeProgress() {
        if (heldSeconds >= fullChargeSeconds) return 1f;
        return Math.max(0f, (heldSeconds - NYAM_BITE_TAP_SECONDS) / (fullChargeSeconds - NYAM_BITE_TAP_SECONDS));
    }

    public void resolvePendingAttack() {
        PendingAttack action = pending;
        if (action == PendingAttack.NONE) return;
        pending = PendingAttack.NONE;
        if (!player.getCollision().active || player.getComponent(RuntimePlayerComponent.class).isDefeated()) return;

        float range = stats.get(Stat.RANGE);
        float damage = stats.get(Stat.DAMAGE);
        if (action == PendingAttack.SHOT) {
            float charge = pendingShotCharge;
            float power = stats.get(Stat.POWER);
            float shotRange = NYAM_BEAM_MIN_RANGE_TILES + range * charge;
            float shotDamage = damage * (NYAM_BEAM_MIN_DAMAGE_FACTOR + (1f - NYAM_BEAM_MIN_DAMAGE_FACTOR) * charge);
            float shotSpeed = NYAM_BEAM_BASE_SPEED * (1f + NYAM_BEAM_POWER_SPEED_FACTOR
                    * (power - NYAM_BEAM_POWER_REFERENCE));
            fire.fire(player, facing, shotRange, shotDamage, shotSpeed, charge >= 1f);
            recoveryDuration = NYAM_FULL_SHOT_RECOVERY_SECONDS * charge / (1f + NYAM_RECOVERY_POWER_FACTOR * power);
            recoveryRemaining = recoveryDuration;
            return;
        }

        if (gestureShape == null || gestureShapeRange != range) {
            float reach = NYAM_BITE_REACH_REFERENCE_TILES * (1f + (range - NYAM_BITE_RANGE_REFERENCE)
                    / (range + NYAM_BITE_RANGE_SCALE));
            gestureShape = CombatShape.roundedFront(reach);
            gestureShapeRange = range;
        }
        gestureFacing = facing;
        RuntimeCombatSystem combat = RuntimeExecutionContext.currentCombat();
        attack.activate(gestureShape, gestureFacing, target -> target.getComponent(RuntimeWearReceiver.class) != null
                        || target.getComponent(RuntimeBubbleComponent.class) != null,
                1, (source, target) -> applyBite(source, target, damage));
        combat.resolveAttack(player, attack);
        attack.close();

        gestureRemaining = NYAM_BITE_GESTURE_SECONDS;
        cooldown = 1f / stats.get(Stat.CADENCE);
    }

    private boolean applyBite(RuntimeActor source, RuntimeActor target, float damage) {
        RuntimeBubbleComponent bubble = target.getComponent(RuntimeBubbleComponent.class);
        if (bubble != null) return bubble.requestBurst(target, source, damage);
        RuntimeWearReceiver wear = target.getComponent(RuntimeWearReceiver.class);
        return wear != null && wear.receiveWear(target, source, damage);
    }

    boolean placeBiteGesture(CombatShape.Placed output) {
        if (gestureRemaining == 0) return false;
        gestureShape.place(player, gestureFacing, output);
        return true;
    }
}
