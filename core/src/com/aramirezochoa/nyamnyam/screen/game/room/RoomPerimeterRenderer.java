package com.aramirezochoa.nyamnyam.screen.game.room;

import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.graphics.g2d.TextureRegion;

import java.util.ArrayList;
import java.util.List;

/** Draws the park frame first and its independent lamp overlays afterwards, using media-owned textures. */
public final class RoomPerimeterRenderer {
    private record Draw(TextureRegion region, RoomPerimeterLayout.Placement placement) { }
    private final TextureAtlas atlas;
    private final RoomPerimeterLayout layout;
    private final List<Draw> draws = new ArrayList<>();
    private RoomInstance cachedRoom;

    public RoomPerimeterRenderer(TextureAtlas atlas, FileHandle catalog, long seed) {
        this.atlas = atlas;
        layout = new RoomPerimeterLayout(catalog, seed);
    }

    public void render(RoomInstance room, SpriteBatch batch) {
        if (cachedRoom != room) {
            draws.clear();
            for (RoomPerimeterLayout.Placement placement : layout.compose(room)) {
                TextureRegion source = atlas.findRegion(placement.region());
                if (source == null || source.getRegionWidth() != placement.width() * 16
                        || source.getRegionHeight() != placement.height() * 16) {
                    throw new IllegalArgumentException("Missing or incorrectly sized perimeter asset: " + placement.region());
                }
                TextureRegion region = new TextureRegion(source);
                region.flip(placement.flipX(), placement.flipY());
                draws.add(new Draw(region, placement));
            }
            cachedRoom = room;
        }
        float tile = room.getTileSize();
        for (Draw draw : draws) {
            RoomPerimeterLayout.Placement placement = draw.placement();
            batch.draw(draw.region(), placement.x() * tile, placement.y() * tile,
                    placement.width() * tile, placement.height() * tile);
        }
    }
}
