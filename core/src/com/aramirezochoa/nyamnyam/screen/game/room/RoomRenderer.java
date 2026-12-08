package com.aramirezochoa.nyamnyam.screen.game.room;

import com.aramirezochoa.nyamnyam.Constant;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Matrix4;

/** Renders room materials using the visual assignment stored on the runtime room. */
public class RoomRenderer {

    private final SpriteBatch batch = new SpriteBatch();
    private final TextureRegion[] tileRegions;
    private final TextureRegion[] platformRegions;
    private final int tilesetColumns;

    public RoomRenderer(Texture tilesTexture) {
        tilesetColumns = tilesTexture.getWidth() / Constant.TERRAIN_TEXTURE_TILE_PIXELS;
        int tileRows = tilesTexture.getHeight() / Constant.TERRAIN_TEXTURE_TILE_PIXELS;
        int tileCount = tilesetColumns * tileRows;
        tileRegions = new TextureRegion[tileCount];
        platformRegions = new TextureRegion[tileCount];
        for (int tileIndex = 0; tileIndex < tileCount; tileIndex++) {
            int x = tileIndex % tilesetColumns * Constant.TERRAIN_TEXTURE_TILE_PIXELS;
            int y = tileIndex / tilesetColumns * Constant.TERRAIN_TEXTURE_TILE_PIXELS;
            tileRegions[tileIndex] = new TextureRegion(tilesTexture, x, y, Constant.TERRAIN_TEXTURE_TILE_PIXELS, Constant.TERRAIN_TEXTURE_TILE_PIXELS);
            platformRegions[tileIndex] = new TextureRegion(tilesTexture, x, y, Constant.TERRAIN_TEXTURE_TILE_PIXELS, Constant.TERRAIN_TEXTURE_TILE_PIXELS / 2);
        }
    }

    public void render(RoomInstance room, Matrix4 projection) {
        if (room == null) {
            return;
        }
        batch.setProjectionMatrix(projection);
        batch.setColor(1, 1, 1, 1);
        batch.begin();
        for (int y = 0; y < room.getHeight(); y++) {
            for (int x = 0; x < room.getWidth(); x++) {
                RoomAppearance appearance = room.getAppearanceAt(x, y);
                if (appearance != null) {
                    int tile = room.getTileSize();
                    RoomMaterial material = room.getMaterialAt(x, y);
                    boolean platform = material == RoomMaterial.PLATFORM;
                    float height = platform ? tile / 2f : tile;
                    TextureRegion region = (platform ? platformRegions : tileRegions)[appearance.getTileIndex()];
                    if (material == RoomMaterial.REBOUND) batch.setColor(0.35f, 1f, 1f, 0.45f);
                    batch.draw(region, (x + 1) * tile,
                            (room.getHeight() - y + 1) * tile - height, tile, height);
                    if (material == RoomMaterial.REBOUND) batch.setColor(1, 1, 1, 1);
                }
            }
        }
        batch.end();
    }

    /** Draws implicit enclosure tiles; adjacent areas share the same separator row. */
    public void renderBoundary(RoomInstance room, Matrix4 projection) {
        RoomAppearance appearance = room.getBoundaryAppearance();
        if (appearance == null) return;
        int tile = room.getTileSize();
        batch.setProjectionMatrix(projection);
        batch.setColor(1, 1, 1, 1);
        batch.begin();
        for (int y = 0; y < room.getHeight() + 2; y++) {
            for (int x = 0; x < room.getWidth() + 2; x++) {
                if ((x == 0 || y == 0 || x == room.getWidth() + 1 || y == room.getHeight() + 1)
                        && !isDoorCell(room, x, y)) {
                    batch.draw(tileRegions[appearance.getTileIndex()], x * tile, y * tile, tile, tile);
                }
            }
        }
        batch.end();
    }

    private boolean isDoorCell(RoomInstance room, int x, int y) {
        int tile = room.getTileSize();
        for (RoomConnector door : room.getConnectors()) {
            char side = door.getSlot().charAt(0);
            if ((side == 'W' && x == 0 || side == 'E' && x == room.getWidth() + 1)
                    && y * tile >= door.getY() + tile && y * tile < door.getY() + tile + door.getHeight()) {
                return true;
            }
        }
        return false;
    }

    public void dispose() {
        batch.dispose();
    }
}
