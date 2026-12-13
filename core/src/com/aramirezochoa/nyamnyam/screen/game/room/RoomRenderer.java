package com.aramirezochoa.nyamnyam.screen.game.room;

import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.graphics.g2d.TextureRegion;

/** Draws the park's inactive displays, modular terrain and perimeter without changing collision. */
public class RoomRenderer {
    private static final int TOP = 1, RIGHT = 2, BOTTOM = 4, LEFT = 8;
    private final TextureRegion background;
    private final TextureRegion light;
    private final TextureRegion[] solids;
    private final TextureRegion[] platforms;
    private final TextureRegion[] slabs;
    private final TextureRegion[] frames;

    public RoomRenderer(TextureAtlas atlas) {
        background = regions(atlas, "BG", 1)[0];
        light = regions(atlas, "LIGHT", 1)[0];
        solids = regions(atlas, "SOLID", 16);
        platforms = regions(atlas, "PLATFORM", 4);
        slabs = regions(atlas, "SLAB", 4);
        frames = regions(atlas, "FRAME", 16);
    }

    private static TextureRegion[] regions(TextureAtlas atlas, String name, int count) {
        TextureRegion[] result = new TextureRegion[count];
        for (int i = 0; i < count; i++) {
            result[i] = atlas.findRegion("ENV_" + name, i);
            if (result[i] == null) throw new IllegalArgumentException("Missing environment tile " + name + ":" + i);
        }
        return result;
    }

    /** The caller owns the batch and its projection; all layers use the existing half-meter grid. */
    public void render(RoomInstance room, SpriteBatch batch) {
        float tile = room.getTileSize();
        for (int row = 0; row < room.getHeight(); row++) {
            for (int col = 0; col < room.getWidth(); col++) {
                float x = (col + 1) * tile;
                float y = (room.getHeight() - row) * tile;
                batch.draw(background, x, y, tile, tile);
                RoomMaterial material = room.getMaterialAt(col, row);
                if (material == null) continue;
                TextureRegion region = switch (material) {
                    case SOLID -> solids[solidEdges(room, col, row)];
                    case PLATFORM -> platforms[shelfEnds(room, col, row, material)];
                    case SLAB -> slabs[shelfEnds(room, col, row, material)];
                    case DEFAULT, REBOUND, UPPER_HALF -> null;
                };
                if (region != null) batch.draw(region, x, y, tile, tile);
            }
        }
        for (int y = 0; y < room.getHeight() + 2; y++) {
            for (int x = 0; x < room.getWidth() + 2; x++) {
                if ((x != 0 && y != 0 && x != room.getWidth() + 1 && y != room.getHeight() + 1)
                        || isDoorCell(room, x, y)) continue;
                int edges = (y == 0 ? TOP : 0) | (x == 0 ? RIGHT : 0)
                        | (y == room.getHeight() + 1 ? BOTTOM : 0)
                        | (x == room.getWidth() + 1 ? LEFT : 0);
                batch.draw(frames[edges], x * tile, y * tile, tile, tile);
                if (x > 0 && x < room.getWidth() + 1 && x % 8 == 4) {
                    batch.draw(light, x * tile, y * tile, tile, tile);
                }
            }
        }
    }

    private int solidEdges(RoomInstance room, int col, int row) {
        return (matches(room, col, row - 1, RoomMaterial.SOLID) ? 0 : TOP)
                | (matches(room, col + 1, row, RoomMaterial.SOLID) ? 0 : RIGHT)
                | (matches(room, col, row + 1, RoomMaterial.SOLID) ? 0 : BOTTOM)
                | (matches(room, col - 1, row, RoomMaterial.SOLID) ? 0 : LEFT);
    }

    private int shelfEnds(RoomInstance room, int col, int row, RoomMaterial material) {
        return (matches(room, col - 1, row, material) ? 0 : 1)
                | (matches(room, col + 1, row, material) ? 0 : 2);
    }

    private boolean matches(RoomInstance room, int col, int row, RoomMaterial material) {
        return col >= 0 && row >= 0 && col < room.getWidth() && row < room.getHeight()
                && room.getMaterialAt(col, row) == material;
    }

    private boolean isDoorCell(RoomInstance room, int x, int y) {
        float tile = room.getTileSize();
        for (RoomConnector door : room.getConnectors()) {
            char side = door.getSlot().charAt(0);
            if ((side == 'W' && x == 0 && door.getX() == 0
                    || side == 'E' && x == room.getWidth() + 1 && door.getX() == room.getWidth() * tile)
                    && y * tile >= door.getY() + tile && y * tile < door.getY() + tile + door.getHeight()) {
                return true;
            }
        }
        return false;
    }
}
