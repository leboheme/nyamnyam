package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.aramirezochoa.nyamnyam.screen.game.run.actor.DirectionType;
import com.badlogic.gdx.math.Rectangle;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.BASIC_ENEMY_DAMAGE_HALVES;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.CREATURE_ANGER_SECONDS;

/** Temporary anger and its body-sized contact attack against the player. */
public final class RuntimeAngerComponent implements RuntimeComponent {
    private final CombatShape box = CombatShape.body();
    private final RuntimeAttackComponent contact = new RuntimeAttackComponent();
    private float remaining;

    void start() {
        remaining = CREATURE_ANGER_SECONDS;
        activateContact();
    }

    void stop() {
        remaining = 0;
        contact.close();
    }

    public boolean isAngry() { return remaining > 0; }

    public boolean copyAttackBounds(RuntimeActor actor, Rectangle output) {
        return contact.copyActiveBounds(actor, output);
    }

    @Override public void update(float deltaTime, RuntimeActor actor) {
        if (!isAngry()) return;
        remaining -= deltaTime;
        RuntimeCombatComponent combat = actor.getComponent(RuntimeCombatComponent.class);
        if (!isAngry() || (combat != null && !combat.isActive())) {
            stop();
            return;
        }

        // A sustained overlap may hurt again after the player's invulnerability expires.
        if (contact.contactCount() > 0) activateContact();
        RuntimeExecutionContext.currentCombat().resolveAttack(actor, contact);
    }

    private void activateContact() {
        contact.activate(box, DirectionType.RIGHT, target -> target.getComponent(RuntimePlayerComponent.class) != null,
                1, BASIC_ENEMY_DAMAGE_HALVES);
    }
}
