package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.aramirezochoa.nyamnyam.screen.game.run.runtime.projectile.ProjectileComponent;

/** Applies wear and resolves depleted resistance. */
public final class CreatureHealth implements Health {
    @FunctionalInterface
    public interface WearReaction {
        void accept(Actor source, float remaining);
    }

    private WearReaction wearReaction;

    private final float maximum;
    private float remaining;

    public CreatureHealth(float resistance) {
        maximum = resistance;
        remaining = resistance;
    }

    /** Receives the source and remaining resistance after wear leaves the actor free. */
    public void onWear(WearReaction reaction) { wearReaction = reaction; }

    public float getRemaining() { return remaining; }

    public void restoreHalf() { remaining = maximum / 2f; }

    @Override public boolean receiveDamage(Actor owner, Actor source, DamageType type, float damage) {
        CombatComponent combat = owner.getComponent(CombatComponent.class);
        if (!combat.isActive() || remaining <= 0 || !Float.isFinite(damage) || damage <= 0) return false;

        remaining = Math.max(0, remaining - damage);
        combat.recordWearImpact();
        if (type == DamageType.PROJECTILE) {
            ProjectileComponent shot = source.getComponent(ProjectileComponent.class);
            if (remaining == 0 && shot.onDepleted(owner)) return true;
            source = shot.getSource();
        }
        if (wearReaction != null) wearReaction.accept(source, remaining);
        if (remaining == 0 && combat.isActive()) combat.requestDefeat(source);
        return true;
    }
}
