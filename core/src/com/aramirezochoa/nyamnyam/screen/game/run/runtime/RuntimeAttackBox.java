package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.aramirezochoa.nyamnyam.screen.game.run.actor.DirectionType;
import com.badlogic.gdx.math.Rectangle;

/** An attack rectangle expressed as fractions of the source's physical bounds. */
public final class RuntimeAttackBox {
    private final Rectangle relative;
    private final float minOverlap;

    private RuntimeAttackBox(Rectangle relative, float minOverlap) {
        this.relative = new Rectangle(relative);
        this.minOverlap = minOverlap;
    }

    public static RuntimeAttackBox body() {
        return new RuntimeAttackBox(new Rectangle(0, 0, 1, 1), 0);
    }

    public static RuntimeAttackBox againstHurtboxes(Rectangle relative, float minOverlap) {
        return new RuntimeAttackBox(relative, minOverlap);
    }

    void copyWorldBounds(RuntimeActor source, DirectionType direction, Rectangle output) {
        Rectangle body = source.getCollision().bounds;
        float offset = direction == DirectionType.LEFT ? 1 - relative.x - relative.width : relative.x;
        output.set(body.x + offset * body.width, body.y + relative.y * body.height,
                relative.width * body.width, relative.height * body.height);
    }

    float minOverlap() { return minOverlap; }
}
