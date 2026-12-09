package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.aramirezochoa.nyamnyam.screen.game.run.actor.DirectionType;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.PlayerInput;
import com.aramirezochoa.nyamnyam.screen.game.run.creatures.RuntimeCreatureComponent;
import com.badlogic.gdx.math.Rectangle;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.*;

public final class RuntimePlayerBiteController implements RuntimeComponent {
    private final RuntimeActor player;
    private final RuntimeAttackComponent attack;
    private final RuntimeAttackBox box = RuntimeAttackBox.againstHurtboxes(
            new Rectangle(1, 0, NYAM_BITE_REACH_BODY_WIDTHS, 1), 0);
    private DirectionType facing;
    private boolean pending;
    private float gestureRemaining;
    private boolean wasHeld;
    private float heldSeconds;
    private float cooldown;

    RuntimePlayerBiteController(RuntimeActor player) {
        this.player = player;
        attack = player.addComponent(new RuntimeAttackComponent());
    }

    boolean updateInput(float deltaTime, RuntimeIntent intent, PlayerInput input) {
        cooldown = Math.max(0, cooldown - deltaTime);
        gestureRemaining = Math.max(0, gestureRemaining - deltaTime);
        boolean held = input.action || input.shotDirection != null;
        pending = false;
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
            heldSeconds += deltaTime;
        } else {
            pending = wasHeld && heldSeconds <= NYAM_BITE_TAP_SECONDS && cooldown == 0;
            heldSeconds = 0;
        }
        wasHeld = held;
        if (!held && !pending && gestureRemaining == 0) return false;
        intent.facing = facing;
        return true;
    }

    public void resolvePendingBite() {
        if (!pending) return;
        pending = false;
        if (!player.getCollision().active || player.getComponent(RuntimePlayerComponent.class).isDefeated()) return;

        RuntimeCombatSystem combat = RuntimeExecutionContext.currentCombat();
        attack.activate(box, facing, target -> target.getComponent(RuntimeCreatureComponent.class) != null,
                1, (source, target) -> combat.hit(source, target, 0));
        combat.resolveAttack(player, attack);
        attack.close();

        gestureRemaining = NYAM_BITE_GESTURE_SECONDS;
        cooldown = NYAM_BITE_COOLDOWN_SECONDS;
    }

    boolean copyGestureBounds(Rectangle output) {
        if (gestureRemaining == 0) return false;
        box.copyWorldBounds(player, facing, output);
        return true;
    }
}
