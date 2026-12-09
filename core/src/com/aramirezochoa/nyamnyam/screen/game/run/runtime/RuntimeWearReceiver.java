package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import java.util.function.ObjIntConsumer;

/** Applies wear and resolves depleted resistance. */
public final class RuntimeWearReceiver implements RuntimeComponent {
    private ObjIntConsumer<RuntimeActor> wearReaction;

    /** Receives the source and remaining resistance after wear leaves the actor free. */
    public void onWear(ObjIntConsumer<RuntimeActor> reaction) { wearReaction = reaction; }

    boolean receiveWear(RuntimeActor owner, RuntimeActor source, int amount) {
        RuntimeResistanceComponent resistance = owner.getComponent(RuntimeResistanceComponent.class);
        if (amount <= 0 || resistance == null) return false;

        int previous = resistance.getRemaining();
        int remaining = resistance.wearDown(amount);

        boolean reduced = remaining < previous;
        if (!reduced) return false;
        RuntimeCombatComponent combat = owner.getComponent(RuntimeCombatComponent.class);
        if (combat != null) combat.recordWearImpact();
        if (wearReaction != null) wearReaction.accept(source, remaining);
        if (remaining == 0 && combat != null) combat.requestDefeat(source);
        return true;
    }
}
