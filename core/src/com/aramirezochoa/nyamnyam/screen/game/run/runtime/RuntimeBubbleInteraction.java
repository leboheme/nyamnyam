package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.aramirezochoa.nyamnyam.screen.game.run.actor.DirectionType;
import com.badlogic.gdx.math.Rectangle;

/** Supplies a separate bubble contact rectangle in fractions of the actor's current body. */
final class RuntimeBubbleInteraction implements RuntimeComponent {
    enum Response { DIRECTIONAL, BURST_ON_CONTACT }

    private final Rectangle relative;
    private final Response response;

    RuntimeBubbleInteraction(Rectangle relative, Response response) {
        this.relative = new Rectangle(relative);
        this.response = response;
    }

    Response response() { return response; }

    void copyBounds(RuntimeActor actor, Rectangle before, Rectangle now) {
        RuntimeIntentComponent control = actor.getIntentComponent();
        boolean left = control != null && control.getIntent().facing == DirectionType.LEFT;
        float offset = left ? 1 - relative.x - relative.width : relative.x;
        copyRelativeBounds(actor.getPreviousCollisionBounds(), offset, before);
        copyRelativeBounds(actor.getCollision().bounds, offset, now);
    }

    private void copyRelativeBounds(Rectangle body, float offset, Rectangle output) {
        output.set(body.x + offset * body.width, body.y + relative.y * body.height,
                relative.width * body.width, relative.height * body.height);
    }
}
