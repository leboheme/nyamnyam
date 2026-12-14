package com.aramirezochoa.nyamnyam.screen.game.run;

import com.aramirezochoa.nyamnyam.screen.game.room.RoomConnector;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomInstance;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.graphics.g2d.TextureRegion;

/** Park gate presentation over authored connector mouths; navigation keeps its own geometry. */
final class RoomDoorRenderer {
    private final TextureRegion sideOpen, sideClosed, frontOpen, frontClosed;
    private final TextureRegion sideOpenEast, sideClosedEast;

    RoomDoorRenderer(TextureAtlas atlas) {
        sideOpen = require(atlas, "ENV_DOOR_SIDE_OPEN", 24, 80);
        sideClosed = require(atlas, "ENV_DOOR_SIDE_CLOSED", 24, 80);
        frontOpen = require(atlas, "ENV_DOOR_FRONT_OPEN", 64, 80);
        frontClosed = require(atlas, "ENV_DOOR_FRONT_CLOSED", 64, 80);
        sideOpenEast = flipped(sideOpen);
        sideClosedEast = flipped(sideClosed);
    }

    private static TextureRegion require(TextureAtlas atlas, String name, int width, int height) {
        TextureRegion region = atlas.findRegion(name);
        if (region == null || region.getRegionWidth() != width || region.getRegionHeight() != height) {
            throw new IllegalArgumentException("Missing or incorrectly sized park door: " + name);
        }
        return region;
    }

    private static TextureRegion flipped(TextureRegion source) {
        TextureRegion result = new TextureRegion(source);
        result.flip(true, false);
        return result;
    }

    void render(PlacedRoom placement, SpriteBatch batch) {
        RoomInstance room = placement.getRoom();
        float tile = room.getTileSize();
        for (RoomConnector door : room.getConnectors()) {
            if (placement.getLink(door.getSlot()) == null) continue;
            boolean open = room.isCombatCleared();
            float bottom = door.getY() + tile;
            switch (door.getSide()) {
                case WEST -> batch.draw(open ? sideOpen : sideClosed,
                        0, bottom, tile * 1.5f, tile * 5f);
                case EAST -> batch.draw(open ? sideOpenEast : sideClosedEast,
                        (room.getWidth() + 0.5f) * tile, bottom, tile * 1.5f, tile * 5f);
                case NORTH, SOUTH -> batch.draw(open ? frontOpen : frontClosed,
                        door.getX() + tile + door.getWidth() / 2f - tile * 2f,
                        bottom, tile * 4f, tile * 5f);
            }
        }
    }
}
