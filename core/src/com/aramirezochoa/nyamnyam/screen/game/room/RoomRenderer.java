package com.aramirezochoa.nyamnyam.screen.game.room;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Matrix4;

import static com.aramirezochoa.nyamnyam.Constant.WORLD_PIXELS_PER_TILE;

/** Draws the prototype terrain and its enclosure in world coordinates. */
public class RoomRenderer {
    private static final Color DARK = new Color(0x181818ff);
    private static final float SURFACE_HEIGHT = 4f / WORLD_PIXELS_PER_TILE;
    private static final int DASHES_PER_TILE = 4;

    private final ShapeRenderer shapes = new ShapeRenderer();

    public void render(RoomInstance room, Matrix4 projection) {
        shapes.setProjectionMatrix(projection);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        shapes.setColor(DARK);
        int tile = room.getTileSize();
        for (int row = 0; row < room.getHeight(); row++) {
            for (int col = 0; col < room.getWidth(); col++) {
                RoomMaterial material = room.getMaterialAt(col, row);
                if (material == null) continue;
                float x = (col + 1) * tile;
                float top = (room.getHeight() - row + 1) * tile;
                float thickness = tile * SURFACE_HEIGHT;
                switch (material) {
                    case SOLID -> shapes.rect(x, top - tile, tile, tile);
                    case UPPER_HALF -> shapes.rect(x, top - tile / 2f, tile, tile / 2f);
                    case SLAB -> shapes.rect(x, top - thickness, tile, thickness);
                    case PLATFORM -> {
                        float pitch = tile / (float) DASHES_PER_TILE;
                        for (int dash = 0; dash < DASHES_PER_TILE; dash++) {
                            shapes.rect(x + dash * pitch, top - thickness, pitch * 0.75f, thickness);
                        }
                    }
                    case DEFAULT, REBOUND -> { }
                }
            }
        }
        for (int y = 0; y < room.getHeight() + 2; y++) {
            for (int x = 0; x < room.getWidth() + 2; x++) {
                if ((x == 0 || y == 0 || x == room.getWidth() + 1 || y == room.getHeight() + 1)
                        && !isDoorCell(room, x, y)) {
                    shapes.rect(x * tile, y * tile, tile, tile);
                }
            }
        }
        shapes.end();
    }

    private boolean isDoorCell(RoomInstance room, int x, int y) {
        int tile = room.getTileSize();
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

    public void dispose() {
        shapes.dispose();
    }
}
