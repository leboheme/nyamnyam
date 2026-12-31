package com.aramirezochoa.nyamnyam.screen.game.run;

import com.aramirezochoa.nyamnyam.screen.game.room.RoomConnector;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomBubbleEmitter;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomBubbleEmitterConfig.Direction;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomInstance;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomPortal;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.graphics.g2d.TextureRegion;

import java.util.IdentityHashMap;
import java.util.EnumMap;
import java.util.Map;
import java.util.Random;

/** Draws the area's doors over authored connector mouths. */
final class RoomDoorRenderer {
    private final TextureRegion sideOpen, sideClosed, frontOpen, frontClosed;
    private final Map<RoomPortal, TextureRegion> portals = new IdentityHashMap<>();
    private final Map<Direction, TextureRegion> emitters = new EnumMap<>(Direction.class);
    private final TextureRegion sideOpenEast, sideClosedEast;

    RoomDoorRenderer(TextureAtlas atlas, TextureAtlas portalAtlas, TextureAtlas emitterAtlas,
                     RoomInstance room, long visualSeed) {
        for (Direction direction : Direction.values()) {
            boolean vertical = direction.x != 0;
            emitters.put(direction, require(emitterAtlas, "ENV_BUBBLE_EMITTER_" + direction.name(),
                    vertical ? 32 : 64, vertical ? 64 : 32));
        }
        TextureRegion[] variants = {require(portalAtlas, "ENV_PORTAL_0", 64, 64),
                require(portalAtlas, "ENV_PORTAL_1", 64, 64)};
        for (RoomPortal mouth : room.getPortals()) {
            long seed = visualSeed ^ ((long) Float.floatToIntBits(mouth.getX()) * 73856093L)
                    ^ ((long) Float.floatToIntBits(mouth.getY()) * 19349663L);
            portals.put(mouth, variants[new Random(seed).nextInt(variants.length)]);
        }
        sideOpen = require(atlas, "ENV_DOOR_SIDE_OPEN", 48, 128);
        sideClosed = require(atlas, "ENV_DOOR_SIDE_CLOSED", 48, 128);
        frontOpen = require(atlas, "ENV_DOOR_FRONT_OPEN", 64, 64);
        frontClosed = require(atlas, "ENV_DOOR_FRONT_CLOSED", 64, 64);
        sideOpenEast = flipped(sideOpen);
        sideClosedEast = flipped(sideClosed);
    }

    private static TextureRegion require(TextureAtlas atlas, String name, int width, int height) {
        TextureRegion region = atlas.findRegion(name);
        if (region == null || region.getRegionWidth() != width || region.getRegionHeight() != height) {
            throw new IllegalArgumentException("Missing or incorrectly sized environment region: " + name);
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
        for (RoomBubbleEmitter emitter : room.getBubbleEmitters()) {
            boolean vertical = emitter.direction.x != 0;
            float x = emitter.x - (emitter.direction == Direction.WEST ? tile : 0);
            float y = emitter.y - (emitter.direction == Direction.SOUTH ? tile : 0);
            batch.draw(emitters.get(emitter.direction), x, y,
                    vertical ? tile : emitter.length, vertical ? emitter.length : tile);
        }
        for (RoomPortal mouth : room.getPortals()) {
            if (mouth.getDestination() != null) {
                batch.draw(portals.get(mouth), mouth.getX(), mouth.getY(), mouth.getLength(), mouth.getLength());
            }
        }
        for (RoomConnector door : room.getConnectors()) {
            if (placement.getLink(door.getSlot()) == null) continue;
            boolean open = room.isCombatCleared();
            float bottom = door.getY() + tile;
            switch (door.getSide()) {
                case WEST -> batch.draw(open ? sideOpen : sideClosed,
                        door.getX(), bottom, tile * 1.5f, tile * 4f);
                case EAST -> batch.draw(open ? sideOpenEast : sideClosedEast,
                        door.getX() + tile * 0.5f, bottom, tile * 1.5f, tile * 4f);
                case NORTH, SOUTH -> batch.draw(open ? frontOpen : frontClosed,
                        door.getX() + tile + door.getWidth() / 2f - tile,
                        bottom, tile * 2f, tile * 2f);
            }
        }
    }
}
