package com.aramirezochoa.nyamnyam.screen.game.room;

import com.aramirezochoa.nyamnyam.screen.game.core.entity.bubble.Bubble;

/** Segment coordinates in interior pixels, before the implicit room margin. */
public class RoomBubbleEmitterConfig {
    public enum Direction {
        NORTH(0, 1), SOUTH(0, -1), EAST(1, 0), WEST(-1, 0);
        public final int x, y;
        Direction(int x, int y) { this.x = x; this.y = y; }
    }
    public Bubble.Content type;
    public Direction direction;
    public float x, y, length;
}
