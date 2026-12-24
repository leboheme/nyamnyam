package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.aramirezochoa.nyamnyam.screen.game.run.runtime.projectile.ProjectileComponent;
import java.util.function.BooleanSupplier;

/** Applies wear and resolves depleted resistance. */
public final class WearReceiver implements ProjectileReceiver {
    @FunctionalInterface
    public interface WearReaction {
        void accept(Actor source, float remaining);
    }

    private WearReaction wearReaction;

    /** Receives the source and remaining resistance after wear leaves the actor free. */
    public void onWear(WearReaction reaction) { wearReaction = reaction; }

    @Override public boolean onProjectileHit(Actor owner, Actor projectile) {
        ProjectileComponent shot = projectile.getComponent(ProjectileComponent.class);
        return receiveWear(owner, shot.getSource(), shot.getWear(), () -> shot.onDepleted(owner));
    }

    public boolean receiveWear(Actor owner, Actor source, float amount) {
        return receiveWear(owner, source, amount, () -> false);
    }

    /** Allows the attack to handle depletion before the creature reacts or is defeated. */
    public boolean receiveWear(Actor owner, Actor source, float amount, BooleanSupplier onDepleted) {
        ResistanceComponent resistance = owner.getComponent(ResistanceComponent.class);
        if (!Float.isFinite(amount) || amount <= 0f || resistance == null) return false;

        float previous = resistance.getRemaining();
        float remaining = resistance.wearDown(amount);

        boolean reduced = remaining < previous;
        if (!reduced) return false;
        CombatComponent combat = owner.getComponent(CombatComponent.class);
        if (combat != null) combat.recordWearImpact();
        if (remaining == 0 && onDepleted.getAsBoolean()) return true;
        if (wearReaction != null) wearReaction.accept(source, remaining);
        if (remaining == 0 && combat != null) combat.requestDefeat(source);
        return true;
    }
}
