package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

/** Resolves the minimal runtime combat lifecycle without legacy combat residents. */
public final class RuntimeCombatSystem {
    public void update(RuntimeWorld world) {
        for (int i = world.getActors().size - 1; i >= 0; i--) {
            RuntimeActor actor = world.getActors().get(i);
            RuntimeCombatComponent combat = actor.getComponent(RuntimeCombatComponent.class);
            if (combat != null && combat.consumeDefeatRequest()) {
                actor.getLifecycle().requestRemoval();
            }
        }
    }
}
