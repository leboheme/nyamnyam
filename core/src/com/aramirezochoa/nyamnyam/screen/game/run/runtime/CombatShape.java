package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.aramirezochoa.nyamnyam.screen.game.run.actor.DirectionType;
import com.badlogic.gdx.math.Rectangle;

/** An actor-local combat area, placed independently of the physical collision shape. */
public final class CombatShape {
    private enum Placement { BODY_RELATIVE, ACTOR_LOCAL, ROUNDED_FRONT }
    enum Kind { RECTANGLE, ROUNDED_FRONT }

    public static final class Placed {
        public final Rectangle bounds = new Rectangle();
        Kind kind;
        public boolean left;

        float frontBaseX() { return left ? bounds.x + bounds.width : bounds.x; }
        float centerY() { return bounds.y + bounds.height / 2f; }
    }

    private static final CombatShape BODY = relativeRectangle(new Rectangle(0, 0, 1, 1), 0);
    private final Placement placement;
    private final Rectangle local;
    private final float minOverlap;

    private CombatShape(Placement placement, Rectangle local, float minOverlap) {
        this.placement = placement;
        this.local = new Rectangle(local);
        this.minOverlap = minOverlap;
    }

    public static CombatShape body() { return BODY; }

    public static CombatShape relativeRectangle(Rectangle fractions, float minOverlap) {
        return new CombatShape(Placement.BODY_RELATIVE, fractions, minOverlap);
    }

    public static CombatShape localRectangle(Rectangle bounds) {
        return new CombatShape(Placement.ACTOR_LOCAL, bounds, 0);
    }

    public static CombatShape roundedFront(float reachTiles) {
        return new CombatShape(Placement.ROUNDED_FRONT, new Rectangle(0, 0, reachTiles, 0), 0);
    }

    float minOverlap() { return minOverlap; }

    public void place(Actor actor, DirectionType direction, Placed output) {
        output.kind = placement == Placement.ROUNDED_FRONT ? Kind.ROUNDED_FRONT : Kind.RECTANGLE;
        output.left = direction == DirectionType.LEFT;
        copyWorldBounds(actor, direction, output.bounds);
    }

    void copyWorldBounds(Actor actor, DirectionType direction, Rectangle output) {
        Rectangle body = actor.getCollision().bounds;
        boolean left = direction == DirectionType.LEFT;
        switch (placement) {
            case BODY_RELATIVE -> {
                float offset = left ? 1 - local.x - local.width : local.x;
                output.set(body.x + offset * body.width, body.y + local.y * body.height,
                        local.width * body.width, local.height * body.height);
            }
            case ACTOR_LOCAL -> {
                var position = actor.getTransform().position;
                output.set(position.x + local.x, position.y + local.y, local.width, local.height);
            }
            case ROUNDED_FRONT -> {
                float x = left ? body.x - local.width : body.x + body.width;
                output.set(x, body.y, local.width, body.height);
            }
        }
    }
}
