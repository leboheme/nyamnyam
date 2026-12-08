package com.aramirezochoa.nyamnyam.screen.game.room;

/** Immutable emitter mouth in world coordinates. */
public final class RoomBubbleEmitter {
    public final RoomBubbleContent type;
    public final RoomBubbleEmitterConfig.Direction direction;
    public final float x, y, length;
    public final Float intervalSeconds;

    RoomBubbleEmitter(RoomBubbleEmitterConfig source, int authoredTileSize) {
        type = source.type;
        direction = source.direction;
        x = source.x / authoredTileSize + 1;
        y = source.y / authoredTileSize + 1;
        length = source.length / authoredTileSize;
        intervalSeconds = source.intervalSeconds;
    }
}
