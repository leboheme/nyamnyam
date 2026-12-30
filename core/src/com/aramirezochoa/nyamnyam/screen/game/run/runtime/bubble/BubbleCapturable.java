package com.aramirezochoa.nyamnyam.screen.game.run.runtime.bubble;

import com.aramirezochoa.nyamnyam.screen.game.run.creatures.CreatureType;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Actor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.ActorComponent;

/** Enables bubble capture and identifies the pose to display while suspended. */
public final class BubbleCapturable implements ActorComponent {
    private final CreatureType type;

    public BubbleCapturable(CreatureType type) {
        this.type = type;
    }

    CreatureType getCreatureType() { return type; }

    void captured(Actor owner) {
        for (int i = 0; i < owner.getComponents().size; i++) {
            ActorComponent component = owner.getComponents().get(i);
            if (component instanceof CaptureHandler handler) handler.onCaptured(owner);
        }
    }

    void released(Actor owner) {
        for (int i = 0; i < owner.getComponents().size; i++) {
            ActorComponent component = owner.getComponents().get(i);
            if (component instanceof CaptureHandler handler) handler.onReleased(owner);
        }
    }
}
