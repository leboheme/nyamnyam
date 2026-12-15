package com.aramirezochoa.nyamnyam.screen.game.room;

import static com.aramirezochoa.nyamnyam.Constant.WORLD_TILE_PIXELS;

import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.graphics.g2d.TextureRegion;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** Draws the park frame first and its independent lamp overlays afterwards, using media-owned textures. */
public final class RoomPerimeterRenderer {
    private record Draw(TextureRegion region, RoomPerimeterLayout.Placement placement) { }
    private final TextureAtlas atlas;
    private final RoomPerimeterLayout layout;
    private final TextureRegion glow;
    private final List<Draw> draws = new ArrayList<>();
    private RoomInstance cachedRoom;

    public RoomPerimeterRenderer(TextureAtlas atlas, FileHandle catalog, long seed, Set<String> linkedSlots) {
        this.atlas = atlas;
        layout = new RoomPerimeterLayout(catalog, seed, linkedSlots);
        glow = atlas.findRegion("ENV_LIGHT_GLOW", 0);
        if (glow == null) throw new IllegalArgumentException("Missing lamp glow mask");
    }

    public void render(RoomInstance room, SpriteBatch batch) {
        if (cachedRoom != room) {
            draws.clear();
            for (RoomPerimeterLayout.Placement placement : layout.compose(room)) {
                TextureRegion source = atlas.findRegion(placement.region());
                if (source == null || source.getRegionWidth() != placement.width() * WORLD_TILE_PIXELS
                        || source.getRegionHeight() != placement.height() * WORLD_TILE_PIXELS) {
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
            if (draw.placement().light()) continue;
            renderDraw(batch, draw, tile);
        }
        float color = batch.getPackedColor();
        int src = batch.getBlendSrcFunc(), dst = batch.getBlendDstFunc();
        int srcAlpha = batch.getBlendSrcFuncAlpha(), dstAlpha = batch.getBlendDstFuncAlpha();
        try {
            batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
            batch.setColor(1f, 0.62f, 0.18f, 0.30f);
            for (Draw draw : draws) {
                if (!draw.placement().light()) continue;
                RoomPerimeterLayout.Placement placement = draw.placement();
                // The lamp occupies native pixels x=2..13, y=3..6 in the upper frame tile.
                float centerX = placement.x() * tile + tile * 0.5f;
                float centerY = placement.y() * tile + tile * 11f / 16f;
                float bottom = centerY - tile * 0.75f;
                float fullHeight = tile * 1.5f;
                float height = Math.min(fullHeight, (room.getHeight() + 2) * tile - bottom);
                float topV = glow.getV2() - (glow.getV2() - glow.getV()) * height / fullHeight;
                batch.draw(glow.getTexture(), centerX - tile * 1.5f, bottom, tile * 3f, height,
                        glow.getU(), glow.getV2(), glow.getU2(), topV);
            }
        } finally {
            batch.setBlendFunctionSeparate(src, dst, srcAlpha, dstAlpha);
            batch.setPackedColor(color);
        }
        for (Draw draw : draws) {
            if (draw.placement().light()) renderDraw(batch, draw, tile);
        }
    }

    private void renderDraw(SpriteBatch batch, Draw draw, float tile) {
        RoomPerimeterLayout.Placement placement = draw.placement();
        batch.draw(draw.region(), placement.x() * tile, placement.y() * tile,
                placement.width() * tile, placement.height() * tile);
    }
}
