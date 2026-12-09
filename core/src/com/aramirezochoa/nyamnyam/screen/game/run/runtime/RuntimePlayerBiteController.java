package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.aramirezochoa.nyamnyam.screen.game.run.actor.DirectionType;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.PlayerInput;
import com.aramirezochoa.nyamnyam.media.MediaManager;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.math.Rectangle;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.*;

public final class RuntimePlayerBiteController implements RuntimeComponent {
    private final RuntimeActor player;
    private final RuntimeAttackComponent attack;
    private final RuntimeAttackBox box = RuntimeAttackBox.againstHurtboxes(
            new Rectangle(1, 0, NYAM_BITE_REACH_BODY_WIDTHS, 1), 0);
    private DirectionType facing;
    private enum PendingAttack { NONE, BITE, PARTIAL_SHOT, FULL_SHOT }

    private final RuntimePlayerFireController fire;
    private PendingAttack pending = PendingAttack.NONE;
    private float gestureRemaining;
    private boolean wasHeld;
    private float heldSeconds;
    private float cooldown;
    private float recoveryRemaining;
    private float recoveryDuration;
    private float pendingShotCharge;

    RuntimePlayerBiteController(RuntimeActor player, TextureAtlas atlas, MediaManager media) {
        this.player = player;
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
            if (!wasHeld && gestureRemaining == 0) {
                facing = input.shotDirection == null ? intent.facing : input.shotDirection;
            }
            heldSeconds = Math.min(NYAM_FULL_CHARGE_SECONDS, heldSeconds + deltaTime);
        } else {
            if (wasHeld && heldSeconds > NYAM_BITE_TAP_SECONDS) {
                if (recoveryRemaining == 0) {
                    pendingShotCharge = heldSeconds / NYAM_FULL_CHARGE_SECONDS;
                    pending = isFullyCharged() ? PendingAttack.FULL_SHOT : PendingAttack.PARTIAL_SHOT;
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
            return heldSeconds / NYAM_FULL_CHARGE_SECONDS;
        }
        return 0;
    }

    private boolean isFullyCharged() { return heldSeconds >= NYAM_FULL_CHARGE_SECONDS; }

    public void resolvePendingAttack() {
        PendingAttack action = pending;
        if (action == PendingAttack.NONE) return;
        pending = PendingAttack.NONE;
        if (!player.getCollision().active || player.getComponent(RuntimePlayerComponent.class).isDefeated()) return;

        if (action != PendingAttack.BITE) {
            float range = action == PendingAttack.FULL_SHOT
                    ? NYAM_FULL_SHOT_RANGE_TILES : NYAM_PARTIAL_SHOT_RANGE_TILES;
            fire.fire(player, facing, range, action == PendingAttack.FULL_SHOT);
            recoveryDuration = NYAM_FULL_SHOT_RECOVERY_SECONDS * pendingShotCharge;
            recoveryRemaining = recoveryDuration;
            return;
        }

        RuntimeCombatSystem combat = RuntimeExecutionContext.currentCombat();
        attack.activate(box, facing, target -> target.getComponent(RuntimeWearReceiver.class) != null
                        || target.getComponent(RuntimeBubbleComponent.class) != null,
                1, this::applyBite);
        combat.resolveAttack(player, attack);
        attack.close();

        gestureRemaining = NYAM_BITE_GESTURE_SECONDS;
        cooldown = NYAM_BITE_COOLDOWN_SECONDS;
    }

    private boolean applyBite(RuntimeActor source, RuntimeActor target) {
        RuntimeBubbleComponent bubble = target.getComponent(RuntimeBubbleComponent.class);
        if (bubble != null) return bubble.requestBurst(target, source, NYAM_BITE_WEAR);
        RuntimeWearReceiver wear = target.getComponent(RuntimeWearReceiver.class);
        return wear != null && wear.receiveWear(target, source, NYAM_BITE_WEAR);
    }

    boolean copyGestureBounds(Rectangle output) {
        if (gestureRemaining == 0) return false;
        box.copyWorldBounds(player, facing, output);
        return true;
    }
}
