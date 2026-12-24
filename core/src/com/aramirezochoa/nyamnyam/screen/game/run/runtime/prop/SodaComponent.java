package com.aramirezochoa.nyamnyam.screen.game.run.runtime.prop;

import com.aramirezochoa.nyamnyam.media.MediaManager;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Actor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.ActorComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Renderer;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RoomSimulationContext;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Transform;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.effect.EffectFactory;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.utils.Array;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.*;

/** A soda shakes, builds pressure and detonates when its own fuse expires. */
final class SodaComponent implements ActorComponent, Renderer {
    private final MediaManager media;
    private final Array<AtlasRegion> shake, pressure;
    private float elapsed;

    SodaComponent(TextureAtlas atlas, MediaManager media) {
        this.media = media;
        shake = atlas.findRegions("SODA_SHAKE");
        pressure = atlas.findRegions("SODA_PRESSURE");
        if (shake.isEmpty() || pressure.size < 2) throw new IllegalStateException("Missing soda poses");
    }

    @Override public void update(float deltaTime, Actor actor) {
        elapsed += deltaTime;
        if (elapsed < SODA_FUSE_SECONDS) return;
        var terrain = RoomSimulationContext.currentTerrain();
        var bounds = actor.getCollision().bounds;
        float x = bounds.x + bounds.width / 2;
        float y = bounds.y + bounds.height / 2;
        float tileSize = terrain.getTileSize();
        if (terrain.blocksSight(MathUtils.floor(x / tileSize), MathUtils.floor(y / tileSize))) {
            EffectFactory.addExplosionVisual(x, y, SODA_BLAST_RADIUS_METERS, SODA_BLAST_VISUAL_SECONDS);
        } else {
            EffectFactory.detonate(actor, SODA_BLAST_RADIUS_METERS, SODA_DAMAGE_HALVES,
                    SODA_BLAST_VISUAL_SECONDS, SODA_CREATURE_WEAR, true);
        }
        media.playSound(MediaManager.SOUND_EXPLOSION);
        actor.getLifecycle().requestRemoval();
    }

    @Override public void render(Actor actor, SpriteBatch batch) {
        float progress = elapsed / SODA_FUSE_SECONDS;
        AtlasRegion frame;
        if (progress < 0.5f) {
            frame = shake.get((int) (elapsed / 0.12f) % shake.size);
        } else if (progress < 0.7f) {
            frame = pressure.first();
        } else {
            frame = pressure.get(1 + (int) (elapsed / 0.07f) % (pressure.size - 1));
        }
        Transform body = actor.getTransform();
        float x = body.position.x + (body.size.x - SODA_SPRITE_SIZE) / 2;
        batch.draw(frame, x, body.position.y, SODA_SPRITE_SIZE, SODA_SPRITE_SIZE);
    }
}
