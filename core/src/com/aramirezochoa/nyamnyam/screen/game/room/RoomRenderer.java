package com.aramirezochoa.nyamnyam.screen.game.room;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import java.util.HashMap;
import java.util.Map;

/** Draws the park's projected displays, modular terrain and perimeter without changing collision. */
public class RoomRenderer {
    private static final int TOP = 1, RIGHT = 2, BOTTOM = 4, LEFT = 8;
    private final RoomBackgroundRenderer background;
    private final RoomPerimeterRenderer perimeter;
    private final TextureRegion[] edges;
    private final TextureRegion[] platformEnds;
    private final TextureRegion[] slabEnds;
    private final RoomTileComposition composition;
    private final Map<String, TextureRegion> modules = new HashMap<>();

    public RoomRenderer(TextureAtlas atlas, RoomTileCatalog catalog, long seed) {
        background = new RoomBackgroundRenderer(atlas);
        perimeter = new RoomPerimeterRenderer(atlas,
                Gdx.files.internal("data/game/environment-perimeter.json"), seed ^ 0x5041524bL);
        edges = regions(atlas, "EDGE", 16);
        platformEnds = regions(atlas, "PLATFORM_END", 4);
        slabEnds = regions(atlas, "SLAB_END", 4);
        composition = new RoomTileComposition(catalog, seed);
        for (RoomTileCatalog.Piece piece : catalog.getPieces()) {
            TextureRegion region = atlas.findRegion(piece.region());
            if (region == null || region.getRegionWidth() != piece.width() * 16
                    || region.getRegionHeight() != piece.height() * 16) {
                throw new IllegalArgumentException("Missing or incorrectly sized module: " + piece.region());
            }
            modules.put(piece.region(), region);
        }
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
        background.render(room, batch);
        for (RoomTileComposition.Placement placement : composition.getPlacements(room)) {
            RoomTileCatalog.Piece piece = placement.piece();
            batch.draw(modules.get(piece.region()), (placement.col() + 1) * tile,
                    (room.getHeight() - placement.row() - piece.height() + 1) * tile,
                    piece.width() * tile, piece.height() * tile);
        }
        for (int row = 0; row < room.getHeight(); row++) {
            for (int col = 0; col < room.getWidth(); col++) {
                float x = (col + 1) * tile;
                float y = (room.getHeight() - row) * tile;
                RoomMaterial material = room.getMaterialAt(col, row);
                if (material == null) continue;
                TextureRegion region = switch (material) {
                    case SOLID -> edges[solidEdges(room, col, row)];
                    case PLATFORM, SLAB -> edges[TOP];
                    case DEFAULT, REBOUND, UPPER_HALF -> null;
                };
                if (region != null) batch.draw(region, x, y, tile, tile);
                if (material == RoomMaterial.PLATFORM || material == RoomMaterial.SLAB) {
                    int ends = (matches(room, col - 1, row, material) ? 0 : 1)
                            | (matches(room, col + 1, row, material) ? 0 : 2);
                    batch.draw((material == RoomMaterial.PLATFORM ? platformEnds : slabEnds)[ends],
                            x, y, tile, tile);
                }
            }
        }
        perimeter.render(room, batch);
    }

    private int solidEdges(RoomInstance room, int col, int row) {
        return (matches(room, col, row - 1, RoomMaterial.SOLID) ? 0 : TOP)
                | (matches(room, col + 1, row, RoomMaterial.SOLID) ? 0 : RIGHT)
                | (matches(room, col, row + 1, RoomMaterial.SOLID) ? 0 : BOTTOM)
                | (matches(room, col - 1, row, RoomMaterial.SOLID) ? 0 : LEFT);
    }

    private boolean matches(RoomInstance room, int col, int row, RoomMaterial material) {
        return col >= 0 && row >= 0 && col < room.getWidth() && row < room.getHeight()
                && room.getMaterialAt(col, row) == material;
    }

}
