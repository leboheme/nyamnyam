package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

/** Applies wear and resolves depleted resistance. */
public final class RuntimeWearReceiver implements RuntimeComponent {
    @FunctionalInterface
    public interface WearReaction {
        void accept(RuntimeActor source, float remaining);
    }

    private WearReaction wearReaction;

    /** Receives the source and remaining resistance after wear leaves the actor free. */
    public void onWear(WearReaction reaction) { wearReaction = reaction; }

    boolean receiveWear(RuntimeActor owner, RuntimeActor source, float amount) {
        RuntimeResistanceComponent resistance = owner.getComponent(RuntimeResistanceComponent.class);
        if (!Float.isFinite(amount) || amount <= 0f || resistance == null) return false;

        float previous = resistance.getRemaining();
        float remaining = resistance.wearDown(amount);

        boolean reduced = remaining < previous;
        if (!reduced) return false;
        RuntimeCombatComponent combat = owner.getComponent(RuntimeCombatComponent.class);
        if (combat != null) combat.recordWearImpact();
        if (wearReaction != null) wearReaction.accept(source, remaining);
        if (remaining == 0 && combat != null) combat.requestDefeat(source);
        return true;
    }
}
