package com.aramirezochoa.nyamnyam.screen.game.run.runtime.prop;

import com.aramirezochoa.nyamnyam.screen.game.room.BreakableBlockSpawn;
import com.aramirezochoa.nyamnyam.screen.game.room.FireSpawn;
import com.aramirezochoa.nyamnyam.screen.game.room.ElectricPanelSpawn;
import com.aramirezochoa.nyamnyam.screen.game.room.GlassSpawn;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomInstance;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Actor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.ActorWorld;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.ContactDamageComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.DamageLayer;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Hurtboxes;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.SpriteRenderer;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.TerrainOccupancy;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Transform;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasRegion;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.Array;

import java.util.Random;
import java.util.function.Consumer;

import static com.aramirezochoa.nyamnyam.Constant.WORLD_PIXELS_PER_METER;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.*;

/** Creates fixed scenery props and their independent destruction effects. */
public final class PropFactory {
    private PropFactory() { }

    public static Actor fire(RoomInstance room, FireSpawn spawn, TextureAtlas atlas,
                             FireSpawn.State state, Consumer<FireSpawn.State> onStateChanged) {
        float tile = room.getTileSize();
        Actor actor = new Actor();
        actor.getTransform().set((spawn.x() + 1) * tile, (spawn.y() + 1) * tile, tile, tile);
        actor.getCollision().terrainOnly = true;
        actor.addComponent(DamageLayer.TRAP);
        FireComponent fire = actor.addComponent(new FireComponent(state, onStateChanged));
        actor.addComponent(Hurtboxes.body(owner -> fire.isLit()));
        ContactDamageComponent.attach(actor, FIRE_DAMAGE_HALVES, FIRE_CREATURE_WEAR,
                FIRE_CONTACT_COOLDOWN_SECONDS, owner -> fire.isLit());
        actor.setRenderer(actor.addComponent(new FireRenderer(fire, atlas)));
        actor.syncCollisionBounds();
        return actor;
    }

    public static Actor electricPanel(RoomInstance room, ElectricPanelSpawn spawn, TextureAtlas atlas) {
        float tile = room.getTileSize();
        Actor actor = new Actor();
        actor.getTransform().set((spawn.x() + 1) * tile, (spawn.y() + 1) * tile, tile, tile);
        actor.getCollision().terrainOnly = true;
        actor.addComponent(DamageLayer.TRAP);
        ElectricPanelComponent panel = actor.addComponent(new ElectricPanelComponent(atlas, spawn.pattern()));
        ContactDamageComponent.attach(actor, ELECTRIC_PANEL_DAMAGE_HALVES, ELECTRIC_PANEL_CREATURE_WEAR,
                ELECTRIC_PANEL_CONTACT_COOLDOWN_SECONDS, owner -> panel.isRed());
        actor.setRenderer(panel);
        actor.syncCollisionBounds();
        return actor;
    }

    public static Actor glass(RoomInstance room, GlassSpawn spawn, long visualSeed,
                              TextureAtlas atlas) {
        long seed = visualSeed ^ (spawn.x() * 73856093L) ^ (spawn.y() * 19349663L);
        int variant = new Random(seed).nextInt(3) + 1;
        AtlasRegion artwork = atlas.findRegion("GLASS_VARIANT_" + variant);
        if (artwork == null) throw new IllegalStateException("Missing glass artwork: " + variant);
        float tile = room.getTileSize();
        Actor actor = new Actor();
        actor.getTransform().set((spawn.x() + 1) * tile, (spawn.y() + 1) * tile, tile, tile);
        actor.getCollision().terrainOnly = true;
        actor.addComponent(DamageLayer.TRAP);
        ContactDamageComponent.attach(actor, GLASS_DAMAGE_HALVES, GLASS_CREATURE_WEAR,
                GLASS_CONTACT_COOLDOWN_SECONDS, owner -> owner.getLifecycle().isActive());
        actor.setRenderer((owner, batch) -> {
            Transform transform = owner.getTransform();
            batch.draw(artwork, transform.position.x, transform.position.y - 2f / WORLD_PIXELS_PER_METER,
                    transform.size.x, transform.size.y);
        });
        actor.syncCollisionBounds();
        return actor;
    }

    public static Actor breakableBlock(RoomInstance room, BreakableBlockSpawn spawn, long visualSeed,
                                      TextureAtlas theme, TextureAtlas park, Runnable onDestroyed) {
        long seed = visualSeed ^ (spawn.x() * 73856093L) ^ (spawn.y() * 19349663L);
        String variant = new Random(seed).nextBoolean()
                ? "ENV_BREAKABLE_LIGHT" : "ENV_BREAKABLE_DARK";
        Array<AtlasRegion> frames = theme.findRegions(variant);
        if (frames.size < 2) frames = park.findRegions(variant);
        if (frames.size < 2) throw new IllegalStateException("Missing breakable block artwork: " + variant);
        float tile = room.getTileSize();
        Actor actor = new Actor();
        actor.getTransform().set((spawn.x() + 1) * tile, (spawn.y() + 1) * tile, tile, tile);
        actor.getCollision().terrainOnly = true;
        actor.addComponent(new TerrainOccupancy(room, spawn.x(), room.getHeight() - 1 - spawn.y()));
        actor.addComponent(Hurtboxes.body());
        actor.addComponent(new BreakableComponent(onDestroyed, frames));
        actor.setRenderer(new SpriteRenderer(new TextureRegion(frames.first(), 8, 8, 32, 32)));
        actor.syncCollisionBounds();
        return actor;
    }

    static void addBreakVisual(ActorWorld world, Actor block, Array<AtlasRegion> frames) {
        Actor effect = new Actor();
        Transform body = block.getTransform();
        float padding = body.size.x / 4;
        effect.getTransform().set(body.position.x - padding, body.position.y - padding,
                body.size.x + 2 * padding, body.size.y + 2 * padding);
        effect.getCollision().active = false;
        BreakVisual visual = effect.addComponent(new BreakVisual(frames));
        effect.setRenderer(visual);
        world.add(effect);
    }
}
