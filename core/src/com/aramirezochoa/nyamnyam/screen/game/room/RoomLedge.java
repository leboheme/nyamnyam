package com.aramirezochoa.nyamnyam.screen.game.room;

import com.badlogic.gdx.math.Rectangle;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.LEDGE_OUTER_FRACTION;

/** Both grab regions divide the anchor tile itself; outer means the region nearest the exposed side. */
public final class RoomLedge {
    private final float leftX, rightX, topY;
    private final Rectangle leftOuter, leftInner, rightOuter, rightInner;

    RoomLedge(float x, float topY, int tile, boolean left, boolean right) {
        leftX = x;
        rightX = x + tile;
        this.topY = topY;
        float outerWidth = tile * LEDGE_OUTER_FRACTION, innerWidth = tile - outerWidth;
        float bottom = topY - tile;
        leftOuter = left ? new Rectangle(x, bottom, outerWidth, tile) : null;
        leftInner = left ? new Rectangle(x + outerWidth, bottom, innerWidth, tile) : null;
        rightOuter = right ? new Rectangle(x + innerWidth, bottom, outerWidth, tile) : null;
        rightInner = right ? new Rectangle(x, bottom, innerWidth, tile) : null;
    }

    public float getLeftX() { return leftX; }
    public float getRightX() { return rightX; }
    public float getTopY() { return topY; }
    /** Cached regions are read-only to callers. */
    public Rectangle getOuterZone(boolean left) { return left ? leftOuter : rightOuter; }
    public Rectangle getInnerZone(boolean left) { return left ? leftInner : rightInner; }
}
