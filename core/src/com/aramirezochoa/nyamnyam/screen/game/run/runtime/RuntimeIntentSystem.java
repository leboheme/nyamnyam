package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.aramirezochoa.nyamnyam.screen.game.run.creatures.RuntimeCreatureComponent;
/** Translates per-frame intentions into motion targets before physics resolves them. */
public final class RuntimeIntentSystem {
    public void apply(RuntimeWorld world) {
        for (RuntimeActor actor : world.getActors()) {
            if (!actor.getLifecycle().isActive()) continue;
            RuntimeIntentComponent component = actor.getIntentComponent();
            if (component == null) continue;
            RuntimeIntent intent = component.getIntent();
            RuntimeCreatureComponent creature = actor.getComponent(RuntimeCreatureComponent.class);
            if (creature != null) {
                actor.getMotion().setMovementX(intent.horizontal * creature.getType().getWalkSpeed());
            }
        }
    }
}
