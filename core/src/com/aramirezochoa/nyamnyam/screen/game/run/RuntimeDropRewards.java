package com.aramirezochoa.nyamnyam.screen.game.run;

import com.aramirezochoa.nyamnyam.media.MediaManager;
import com.aramirezochoa.nyamnyam.screen.game.core.CollisionWorld;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.avatar.types.DirectionType;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.meal.MealType;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeActor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeCreatureComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeDropComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeDropFactory;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeTransform;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeWorld;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Array;

import java.util.EnumMap;
import java.util.Random;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.*;

/** Evaluates one reward per eligible spawn and registers the resulting actors. */
final class RuntimeDropRewards {
    private final PlacedArea placement;
    private final RuntimeWorld world;
    private final CollisionWorld terrain;
    private final BubbleTerrain clearance;
    private final ToothHealth health;
    private final MediaManager media;
    private final TextureAtlas atlas;
    private final Random random = new Random();
    private final Array<MealType> fruits = new Array<>();
    private final Array<MealType> vegetables = new Array<>();
    private final EnumMap<PickupType, TextureRegion> toothRegions = new EnumMap<>(PickupType.class);
    private final Vector2 spawn = new Vector2();

    RuntimeDropRewards(PlacedArea placement, RuntimeWorld world, CollisionWorld terrain,
                       BubbleTerrain clearance, ToothHealth health, MediaManager media, TextureAtlas atlas) {
        this.placement = placement;
        this.world = world;
        this.terrain = terrain;
        this.clearance = clearance;
        this.health = health;
        this.media = media;
        this.atlas = atlas;
        for (MealType type : MealType.values()) {
            if (type.isFruit()) fruits.add(type);
            if (type.isVerdure()) vegetables.add(type);
        }
    }

    void onDefeat(RuntimeActor defeated, RuntimeActor player) {
        RuntimeCreatureComponent creature = defeated.getComponent(RuntimeCreatureComponent.class);
        if (creature == null || creature.getRoomRole() != RoomRole.ENEMY
                || !placement.claimEnemyReward(creature.getLayoutSpawnIndex())) return;

        RuntimeTransform body = defeated.getTransform();
        float direction = player == null || body.position.x >= player.getTransform().position.x ? 1 : -1;
        EnemyDropConfig.Profile profile = creature.getDropProfile();
        if (random.nextFloat() < profile.toothDropChance) {
            boolean caries = random.nextFloat() < profile.toothCariesChance;
            boolean half = random.nextFloat() < profile.toothHalfChance;
            PickupType tooth = caries ? (half ? PickupType.TOOTH_CARIES_HALF : PickupType.TOOTH_CARIES)
                    : (half ? PickupType.TOOTH_NORMAL_HALF : PickupType.TOOTH_NORMAL);
            launch(body, TOOTH_PICKUP_SIZE, direction * DROP_HORIZONTAL_SPEED, DROP_UPWARD_SPEED,
                    null, tooth, toothRegion(tooth));
        }

        float roll = random.nextFloat();
        int count = roll < profile.noDropChance ? 0
                : roll < profile.noDropChance + profile.oneDropChance ? 1 : 2;
        for (int i = 0; i < count; i++) {
            Array<MealType> family = random.nextFloat() < profile.fruitChance ? fruits : vegetables;
            MealType food = family.get(random.nextInt(family.size));
            launch(body, food.getDimension().x,
                    (i == 0 ? direction : -direction) * DROP_HORIZONTAL_SPEED,
                    DROP_UPWARD_SPEED * (i == 0 ? 1 : DROP_SECOND_UPWARD_SPEED_MULTIPLIER),
                    food.name(), null, atlas.findRegion(food.name()));
        }
    }

    RoomState snapshot() {
        RoomState state = new RoomState();
        for (RuntimeActor actor : world.getActors()) {
            if (!actor.getLifecycle().isActive()) continue;
            RuntimeDropComponent drop = actor.getComponent(RuntimeDropComponent.class);
            if (drop != null) state.drops.add(new RoomState.Drop(actor, drop));
        }
        return state;
    }

    int spawnPickup(int id, RuntimeActor player) {
        PickupType tooth = PickupType.fromId(id);
        if (tooth == null || player == null || health.isDefeated()) return -1;
        float direction = player.getIntentComponent().getIntent().facing == DirectionType.LEFT ? -1 : 1;
        launch(player.getTransform(), TOOTH_PICKUP_SIZE, direction * DROP_HORIZONTAL_SPEED,
                DROP_UPWARD_SPEED, null, tooth, toothRegion(tooth));
        return id;
    }

    void restore(RoomState state) {
        if (state == null) return;
        for (RoomState.Drop drop : state.drops) {
            PickupType tooth = PickupType.fromId(drop.toothId);
            TextureRegion image = tooth != null ? toothRegion(tooth) : atlas.findRegion(drop.foodId);
            RuntimeActor actor = RuntimeDropFactory.create(drop.x, drop.y, drop.size, drop.vx, drop.vy,
                    drop.foodId, tooth, image, drop.landed, terrain, health, media);
            actor.getTransform().rotation = drop.rotation;
            actor.getMotion().inertia.set(drop.inertiaX, drop.inertiaY);
            world.add(actor);
        }
    }

    private void launch(RuntimeTransform source, float size, float vx, float vy,
                        String foodId, PickupType tooth, TextureRegion image) {
        float tile = terrain.getTileSize();
        float x = MathUtils.clamp(source.position.x + (source.size.x - size) / 2,
                tile, terrain.getWidth() - tile - size);
        float y = MathUtils.clamp(source.position.y + (tooth == null ? (source.size.y - size) / 2 : 0),
                tile, terrain.getHeight() - tile - size);
        if (!terrain.containsBounds(x, y, size, size)) {
            if (clearance.findFreePosition(x, y, size, size, tile, tile, spawn)) {
                x = spawn.x;
                y = spawn.y;
            } else {
                // Narrow gaps can fit the defeated actor without fitting the full reward sprite.
                size = Math.min(size, Math.min(source.size.x, source.size.y));
                x = source.position.x + (source.size.x - size) / 2;
                y = source.position.y + (source.size.y - size) / 2;
            }
        }
        world.add(RuntimeDropFactory.create(x, y, size, vx, vy, foodId, tooth, image,
                false, terrain, health, media));
    }

    private TextureRegion toothRegion(PickupType tooth) {
        TextureRegion region = toothRegions.get(tooth);
        if (region != null) return region;

        // Build the provisional tooth icon as a sprite so the regular actor renderer clips it at portals.
        int size = 20, border = 2, inner = size - border * 2;
        Pixmap pixmap = new Pixmap(size, size, Pixmap.Format.RGBA8888);
        try {
            pixmap.setColor(0xffffffff);
            pixmap.fill();
            pixmap.setColor(0x17151fff);
            pixmap.fillRectangle(border, border, inner, inner);
            pixmap.setColor(tooth.caries ? 0xb5ba83ff : 0xffffffff);
            pixmap.fillRectangle(border, border, inner * tooth.halves / 2, inner);
            region = new TextureRegion(new Texture(pixmap));
            toothRegions.put(tooth, region);
            return region;
        } finally {
            pixmap.dispose();
        }
    }

    void dispose() {
        for (TextureRegion region : toothRegions.values()) region.getTexture().dispose();
        toothRegions.clear();
    }
}
