package com.aramirezochoa.nyamnyam.screen.game.run;

import com.aramirezochoa.nyamnyam.Constant;
import com.aramirezochoa.nyamnyam.media.MediaManager;
import com.aramirezochoa.nyamnyam.screen.game.gui.ToothSprites;
import com.aramirezochoa.nyamnyam.screen.game.room.CollisionWorld;
import com.aramirezochoa.nyamnyam.screen.game.room.TerrainCollisionProfile;
import com.aramirezochoa.nyamnyam.screen.game.room.TerrainQueries;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.DirectionType;
import com.aramirezochoa.nyamnyam.screen.game.run.creatures.CreatureComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Actor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.ActorWorld;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Transform;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.drop.DropComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.drop.DropFactory;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Array;
import java.util.Random;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.*;

/** Evaluates one reward per eligible spawn and registers the resulting actors. */
final class DropRewards {
    private final PlacedRoom placement;
    private final ActorWorld world;
    private final CollisionWorld terrain;
    private final RunState runState;
    private final MediaManager media;
    private final TextureAtlas atlas;
    private final Random random = new Random();
    private final Array<DropFoodType> fruits = new Array<>();
    private final Array<DropFoodType> vegetables = new Array<>();
    private final ToothSprites toothSprites;
    private final Vector2 spawn = new Vector2();

    DropRewards(PlacedRoom placement, ActorWorld world, CollisionWorld terrain,
                       RunState runState, MediaManager media, TextureAtlas atlas) {
        this.placement = placement;
        this.world = world;
        this.terrain = terrain;
        this.runState = runState;
        this.media = media;
        this.atlas = atlas;
        toothSprites = new ToothSprites(atlas);
        for (DropFoodType type : DropFoodType.values()) {
            if (type.isFruit()) fruits.add(type);
            if (type.isVerdure()) vegetables.add(type);
        }
    }

    void onDefeat(Actor defeated, Actor player) {
        CreatureComponent creature = defeated.getComponent(CreatureComponent.class);
        if (creature == null || creature.getRoomRole() != RoomRole.ENEMY
                || !placement.claimEnemyReward(creature.getLayoutSpawnIndex())) return;

        Transform body = defeated.getTransform();
        float direction = player == null || body.position.x >= player.getTransform().position.x ? 1 : -1;
        EnemyDropConfig.Profile profile = creature.getDropProfile();
        if (random.nextFloat() < profile.toothDropChance) {
            boolean caries = random.nextFloat() < profile.toothCariesChance;
            boolean half = random.nextFloat() < profile.toothHalfChance;
            PickupType tooth = caries ? (half ? PickupType.TOOTH_CARIES_HALF : PickupType.TOOTH_CARIES)
                    : (half ? PickupType.TOOTH_NORMAL_HALF : PickupType.TOOTH_NORMAL);
            launch(body, TOOTH_PICKUP_SIZE, direction * DROP_HORIZONTAL_SPEED, DROP_UPWARD_SPEED,
                    null, tooth, pickupRegion(tooth));
        }

        float roll = random.nextFloat();
        int count = roll < profile.noDropChance ? 0
                : roll < profile.noDropChance + profile.oneDropChance ? 1 : 2;
        for (int i = 0; i < count; i++) {
            Array<DropFoodType> family = random.nextFloat() < profile.fruitChance ? fruits : vegetables;
            DropFoodType food = family.get(random.nextInt(family.size));
            launch(body, Constant.CANDY_DIMENSION.x,
                    (i == 0 ? direction : -direction) * DROP_HORIZONTAL_SPEED,
                    DROP_UPWARD_SPEED * (i == 0 ? 1 : DROP_SECOND_UPWARD_SPEED_MULTIPLIER),
                    food.name(), null, atlas.findRegion(food.name()));
        }
    }

    RoomState snapshot() {
        RoomState state = new RoomState();
        for (Actor actor : world.getActors()) {
            if (!actor.getLifecycle().isActive()) continue;
            DropComponent drop = actor.getComponent(DropComponent.class);
            if (drop != null) state.drops.add(new RoomState.Drop(actor, drop));
        }
        return state;
    }

    int spawnPickup(int id, Actor player) {
        PickupType pickup = PickupType.fromId(id);
        if (pickup == null || player == null || runState.getToothHealth().isDefeated()) return -1;
        float direction = player.getIntentComponent().getIntent().facing == DirectionType.LEFT ? -1 : 1;
        float size = pickup == PickupType.SODA ? SODA_PICKUP_SIZE : TOOTH_PICKUP_SIZE;
        launch(player.getTransform(), size, direction * DROP_HORIZONTAL_SPEED,
                DROP_UPWARD_SPEED, null, pickup, pickupRegion(pickup));
        return id;
    }

    void restore(RoomState state) {
        if (state == null) return;
        for (RoomState.Drop drop : state.drops) {
            PickupType pickup = PickupType.fromId(drop.pickupId);
            TextureRegion image = pickup != null ? pickupRegion(pickup) : atlas.findRegion(drop.foodId);
            Actor actor = DropFactory.create(drop.x, drop.y, drop.size, drop.vx, drop.vy,
                    drop.foodId, pickup, image, drop.landed, terrain, runState, media);
            actor.getTransform().rotation = drop.rotation;
            actor.getMotion().inertia.set(drop.inertiaX, drop.inertiaY);
            world.add(actor);
        }
    }

    private void launch(Transform source, float size, float vx, float vy,
                        String foodId, PickupType pickup, TextureRegion image) {
        float tile = terrain.getTileSize();
        float x = MathUtils.clamp(source.position.x + (source.size.x - size) / 2,
                tile, terrain.getWidth() - tile - size);
        float y = MathUtils.clamp(source.position.y + (pickup == null ? (source.size.y - size) / 2 : 0),
                tile, terrain.getHeight() - tile - size);
        CollisionWorld solid = TerrainCollisionProfile.SOLID_ONLY.view(terrain);
        if (!TerrainQueries.isAreaClear(solid, x, y, size, size)) {
            if (TerrainQueries.findFreePosition(solid, x, y, size, size,
                    terrain.getWidth(), terrain.getHeight(), spawn)) {
                x = spawn.x;
                y = spawn.y;
            } else {
                // Narrow gaps can fit the defeated actor without fitting the full reward sprite.
                size = Math.min(size, Math.min(source.size.x, source.size.y));
                x = source.position.x + (source.size.x - size) / 2;
                y = source.position.y + (source.size.y - size) / 2;
                if (!TerrainQueries.findFreePosition(solid, x, y, size, size,
                        terrain.getWidth(), terrain.getHeight(), spawn)) return;
                x = spawn.x;
                y = spawn.y;
            }
        }
        world.add(DropFactory.create(x, y, size, vx, vy, foodId, pickup, image,
                false, terrain, runState, media));
    }

    private TextureRegion pickupRegion(PickupType pickup) {
        if (pickup == PickupType.SODA) return atlas.findRegion("SODA_PICKUP", 0);
        return toothSprites.get(pickup.halves, pickup.caries);
    }
}
