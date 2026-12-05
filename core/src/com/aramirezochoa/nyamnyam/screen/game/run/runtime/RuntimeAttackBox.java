package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.aramirezochoa.nyamnyam.screen.game.run.actor.DirectionType;
import com.badlogic.gdx.math.Rectangle;

/** An attack rectangle expressed as fractions of the source's physical bounds. */
public final class RuntimeAttackBox {
    private final Rectangle relative;
    private final boolean useHurtboxes;
    private final float minOverlap;
    private final Rectangle targetBounds = new Rectangle();

    private RuntimeAttackBox(Rectangle relative, boolean useHurtboxes, float minOverlap) {
        this.relative = new Rectangle(relative);
        this.useHurtboxes = useHurtboxes;
        this.minOverlap = minOverlap;
    }

    public static RuntimeAttackBox body() {
        return new RuntimeAttackBox(new Rectangle(0, 0, 1, 1), false, 0);
    }

    public static RuntimeAttackBox againstHurtboxes(Rectangle relative, float minOverlap) {
        return new RuntimeAttackBox(relative, true, minOverlap);
    }

    void copyWorldBounds(RuntimeActor source, DirectionType direction, Rectangle output) {
        Rectangle body = source.getCollision().bounds;
        float offset = direction == DirectionType.LEFT ? 1 - relative.x - relative.width : relative.x;
        output.set(body.x + offset * body.width, body.y + relative.y * body.height,
                relative.width * body.width, relative.height * body.height);
    }

    boolean reaches(Rectangle attack, RuntimeActor target) {
        if (!useHurtboxes) return attack.overlaps(target.getCollision().bounds);

        RuntimeHurtboxes hurtboxes = target.getComponent(RuntimeHurtboxes.class);
        if (hurtboxes == null) return false;
        for (int i = 0; i < hurtboxes.size(); i++) {
            hurtboxes.copyWorldBounds(target, i, targetBounds);
            float width = Math.min(attack.x + attack.width, targetBounds.x + targetBounds.width)
                    - Math.max(attack.x, targetBounds.x);
            float height = Math.min(attack.y + attack.height, targetBounds.y + targetBounds.height)
                    - Math.max(attack.y, targetBounds.y);
            if (width > 0 && height > 0
                    && width * height > minOverlap * Math.min(attack.area(), targetBounds.area())) return true;
        }
        return false;
    }
}
