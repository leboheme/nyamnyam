package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.aramirezochoa.nyamnyam.screen.game.room.RoomAttractor;

/** Marks the bounds of an invisible bubble attraction focus. */
public final class RuntimeBubbleFocus implements RuntimeComponent {
    private RuntimeBubbleFocus() { }

    public static void addTo(RuntimeWorld world, RoomAttractor focus) {
        RuntimeActor actor = new RuntimeActor();
        float width = focus.getAreaWidth(), height = focus.getAreaHeight();
        actor.getTransform().set(focus.getX() - width / 2, focus.getY() - height / 2,
                width, height);
        actor.getCollision().active = false;
        actor.addComponent(new RuntimeBubbleFocus());
        world.add(actor);
    }
}
