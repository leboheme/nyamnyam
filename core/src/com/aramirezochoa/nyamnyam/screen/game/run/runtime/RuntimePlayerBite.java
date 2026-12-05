package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.aramirezochoa.nyamnyam.media.MediaManager;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.PlayerInput;
import com.badlogic.gdx.math.Rectangle;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.NYAM_BITE_ACTIVE_SECONDS;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.NYAM_BITE_MIN_OVERLAP;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.NYAM_BITE_DAMAGE_HALVES;

/** Controls the input, duration and feedback of Nyam's short bite. */
public final class RuntimePlayerBite implements RuntimeComponent {
    private final PlayerInput input;
    private final MediaManager media;
    private final RuntimeAttackBox box = RuntimeAttackBox.againstHurtboxes(
            new Rectangle(0.5f, 0f, 0.5f, 1f), NYAM_BITE_MIN_OVERLAP);
    private float remaining;

    public RuntimePlayerBite(PlayerInput input, MediaManager media) {
        this.input = input;
        this.media = media;
    }

    @Override public void update(float deltaTime, RuntimeActor actor) {
        RuntimeAttackComponent attack = actor.getComponent(RuntimeAttackComponent.class);
        if (!actor.getCollision().active || actor.getComponent(RuntimePlayerComponent.class).isDefeated()) {
            remaining = 0;
            attack.close();
            return;
        }

        boolean active = remaining > 0;
        if (!active && input.bitePressed) {
            attack.activate(box, actor.getIntentComponent().getIntent().facing, target -> true, 1, NYAM_BITE_DAMAGE_HALVES);
            remaining = NYAM_BITE_ACTIVE_SECONDS;
            RuntimePlayerRenderer renderer = actor.getComponent(RuntimePlayerRenderer.class);
            if (renderer != null) renderer.showEating();
        }

        if (remaining > 0) {
            int previousContacts = attack.contactCount();
            attack.evaluate(actor);
            if (attack.contactCount() > previousContacts) media.playSound(MediaManager.SOUND_HIT_PROJECTILE);
        }
        if (active) {
            remaining = Math.max(0, remaining - deltaTime);
            if (remaining == 0) attack.close();
        }
    }
}
