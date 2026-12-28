package com.aramirezochoa.nyamnyam.screen.game.room;

import com.aramirezochoa.nyamnyam.screen.game.run.EnvironmentTheme;
import com.aramirezochoa.nyamnyam.media.MediaManager;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import java.util.Set;
import static com.aramirezochoa.nyamnyam.Constant.WORLD_PIXELS_PER_METER;

/** Background displays, independently authored substrate/contours/physical faces, then perimeter. */
public final class RoomRenderer {
    private static final float[] SHADOW_ALPHA = {0.10f,0.07f,0.04f,0.02f};
    private final RoomBackgroundRenderer background;
    private final RoomPerimeterRenderer perimeter;
    private final RoomTileCatalog catalog;
    private final long seed;
    private final RoomVisualRenderer visual;
    private final RoomAutotileRenderer autotiles;

    public RoomRenderer(EnvironmentTheme environment, Texture landscape, RoomTileCatalog catalog,
                        long seed, Set<String> linkedSlots, RoomVisualConfig visual, MediaManager media) {
        this.visual = visual == null ? null : new RoomVisualRenderer(visual, media);
        autotiles = visual == null ? null : new RoomAutotileRenderer(environment.atlasFor("ENV_ROOM_"), seed);
        this.catalog=catalog; this.seed=seed;
        background = new RoomBackgroundRenderer(landscape, environment);
        perimeter = new RoomPerimeterRenderer(environment.atlasFor("ENV_PERIMETER_"),
                seed ^ 0x5041524bL, linkedSlots);
    }

    public void renderForeground(RoomInstance room, SpriteBatch batch) {
        if (visual != null) visual.renderForeground(room, batch);
    }

    public void render(RoomInstance room, SpriteBatch batch) {
        background.render(room,batch);
        if (visual != null) {
            visual.render(room, batch);
            autotiles.render(room, batch);
            perimeter.render(room, batch);
            return;
        }
        float color=batch.getPackedColor();
        try {
            for (int step=0;step<SHADOW_ALPHA.length;step++) {
                batch.setColor(0,0,0,SHADOW_ALPHA[step]);
                renderLayer(room,batch,0,(step+1)*4f/WORLD_PIXELS_PER_METER);
                renderLayer(room,batch,2,(step+1)*4f/WORLD_PIXELS_PER_METER);
            }
        } finally { batch.setPackedColor(color); }
        for (int layer=0;layer<3;layer++) renderLayer(room,batch,layer,0);
        perimeter.render(room,batch);
    }

    private void renderLayer(RoomInstance room, SpriteBatch batch, int layer, float down) {
        float tile=room.getTileSize();
        for (int row=0;row<room.getHeight();row++) for (int col=0;col<room.getWidth();col++) {
            int border=room.getTerrainBorderAt(col,row);
            TextureRegion region;
            if (layer==0) region=border<0 ? null : catalog.base(seed,col,row);
            else if (layer==1) region=border<0 ? null : catalog.border(border);
            else region=physical(room,col,row);
            if (region!=null) batch.draw(region,(col+1)*tile,(room.getHeight()-row)*tile-down,tile,tile);
        }
    }

    private TextureRegion physical(RoomInstance room,int x,int y) {
        int mask=room.getCollisionTypeAt(x,y).faceMask();
        if (mask==0 || mask==TileType.SOLID.getMask()) return null;
        if (mask==1) {
            boolean left=hasTop(room,x-1,y),right=hasTop(room,x+1,y);
            String terminal=!left && !right ? "collision_top_isolated"
                    : !left ? "collision_top_end_left" : !right ? "collision_top_end_right" : null;
            TextureRegion region=terminal==null ? null : catalog.optional(terminal);
            if (region!=null) return region;
        }
        return catalog.collision(mask);
    }

    private boolean hasTop(RoomInstance room,int x,int y) {
        return x>=0 && x<room.getWidth() && room.getCollisionTypeAt(x,y).supportsTop();
    }
}
