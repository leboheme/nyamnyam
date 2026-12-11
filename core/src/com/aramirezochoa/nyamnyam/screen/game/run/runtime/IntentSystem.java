package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.aramirezochoa.nyamnyam.screen.game.run.creatures.CreatureComponent;
/** Translates per-frame intentions into motion targets before physics resolves them. */
public final class IntentSystem {
    public void apply(ActorWorld world) {
        for (Actor actor : world.getActors()) {
            if (!actor.getLifecycle().isActive()) continue;
            IntentComponent component = actor.getIntentComponent();
            if (component == null) continue;
            Intent intent = component.getIntent();
            CreatureComponent creature = actor.getComponent(CreatureComponent.class);
            if (creature != null) {
                actor.getMotion().setMovementX(intent.horizontal * creature.getWalkSpeed());
            }
        }
    }
}
