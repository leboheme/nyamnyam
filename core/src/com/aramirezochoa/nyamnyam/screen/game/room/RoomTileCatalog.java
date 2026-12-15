package com.aramirezochoa.nyamnyam.screen.game.room;

import static com.aramirezochoa.nyamnyam.Constant.WORLD_TILE_PIXELS;

import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import java.util.ArrayList;
import java.util.List;

/** A theme's substrate variants, fine contours and physical overlays, supplied by data. */
public final class RoomTileCatalog {
    private record Base(TextureRegion region, float weight) { }
    private final List<Base> bases = new ArrayList<>();
    private final TextureRegion[] borders = new TextureRegion[16];
    private final TextureRegion[] collisions = new TextureRegion[8];
    private final TextureAtlas atlas;
    private float totalWeight;

    public RoomTileCatalog(TextureAtlas atlas, FileHandle file) {
        this.atlas = atlas;
        JsonValue root = new JsonReader().parse(file);
        if (root.getInt("version") != 1 || root.getInt("tilePixels") != WORLD_TILE_PIXELS)
            throw new IllegalArgumentException("Unsupported terrain theme: " + file);
        for (JsonValue item : root.require("pieces")) {
            String id = item.getString("id");
            TextureRegion region = atlas.findRegion(id);
            if (region == null || region.getRegionWidth() != WORLD_TILE_PIXELS || region.getRegionHeight() != WORLD_TILE_PIXELS)
                throw new IllegalArgumentException("Missing native-size theme piece: " + id);
            if (item.getString("layer").equals("base")) {
                float weight = item.getFloat("weight");
                if (!Float.isFinite(weight) || weight <= 0) throw new IllegalArgumentException("Invalid weight: " + id);
                bases.add(new Base(region,weight)); totalWeight += weight;
            }
        }
        if (bases.isEmpty() || !Float.isFinite(totalWeight)) throw new IllegalArgumentException("Theme requires weighted bases");
        for (int mask=0;mask<16;mask++) borders[mask]=require("border_"+mask);
        for (int mask=0;mask<8;mask++) collisions[mask]=require("collision_"+mask);
    }

    private TextureRegion require(String id) {
        TextureRegion region=atlas.findRegion(id);
        if (region==null) throw new IllegalArgumentException("Missing theme overlay: " + id);
        return region;
    }
    public TextureRegion border(int mask) { return borders[mask]; }
    public TextureRegion collision(int mask) { return collisions[mask]; }
    public TextureRegion optional(String id) { return atlas.findRegion(id); }

    /** Local coordinate hash: stable across frames/revisits without consuming gameplay randomness. */
    public TextureRegion base(long seed, int x, int y) {
        long hash=seed ^ ((long)x*0x9E3779B97F4A7C15L) ^ ((long)y*0xC2B2AE3D27D4EB4FL);
        hash=(hash^(hash>>>30))*0xBF58476D1CE4E5B9L;
        hash=(hash^(hash>>>27))*0x94D049BB133111EBL;
        hash^=hash>>>31;
        double pick=(hash>>>11)*0x1.0p-53*totalWeight;
        for (int i=0;i<bases.size();i++) {
            Base base=bases.get(i); pick-=base.weight(); if (pick<0) return base.region();
        }
        return bases.get(bases.size()-1).region();
    }
}
