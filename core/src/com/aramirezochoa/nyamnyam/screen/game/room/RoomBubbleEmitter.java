package com.aramirezochoa.nyamnyam.screen.game.room;

import com.aramirezochoa.nyamnyam.screen.game.core.entity.bubble.Bubble;

/** Immutable emitter mouth in world coordinates. */
public final class RoomBubbleEmitter {
    public final Bubble.Content type;
    public final RoomBubbleEmitterConfig.Direction direction;
    public final float x, y, length;

    RoomBubbleEmitter(RoomBubbleEmitterConfig source, int tileSize) {
        type = source.type;
        direction = source.direction;
        x = source.x + tileSize;
        y = source.y + tileSize;
        length = source.length;
    }
}
