package com.aramirezochoa.nyamnyam.screen.game.run;

import com.aramirezochoa.nyamnyam.media.MediaManager;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomAttractor;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomBubbleEmitter;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomCollisionWorld;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomEnemySpawn;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomInstance;
import com.aramirezochoa.nyamnyam.screen.game.room.TerrainQueries;
import com.aramirezochoa.nyamnyam.screen.game.room.TerrainCollisionProfile;
import com.aramirezochoa.nyamnyam.screen.game.room.terrain.RoomPlatformMap;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.PlayerInput;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.DirectionType;
import com.aramirezochoa.nyamnyam.screen.game.run.creatures.CreatureComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.creatures.CreatureFactory;
import com.aramirezochoa.nyamnyam.screen.game.run.creatures.CreatureType;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Actor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.ActorContainment;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.ActorWorld;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.CombatComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.CombatSystem;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.IntentSystem;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.PhysicsSystem;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RoomSimulationContext;
import com.aramirezochoa.nyamnyam.screen.game.run.ai.AirNavigation;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.bubble.BubbleComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.bubble.BubbleFactory;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.effect.EffectFactory;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.player.PlayerShotController;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.player.PlayerComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.player.PlayerFactory;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.player.PlayerRenderer;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.prop.BreakableComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.prop.PropFactory;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.prop.SodaFactory;
import com.aramirezochoa.nyamnyam.screen.game.status.GameStatus;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.*;

/** Owns the actor simulation for one area of the visible room. */
final class RoomRuntime {

    private final ToothHealth health;
    private final RunState runState;
    private final RoomInstance room;
    private final PlacedRoom placement;
    private final GameStatus gameStatus;
    private final MediaManager mediaManager;
    private final TextureAtlas textureAtlas;
    private final RoomCompletionService roomCompletionService;
    private final RoomCollisionWorld collisionWorld;
    private final RoomPlatformMap platformMap;
    private final BubbleTerrain bubbleTerrain;
    private final RunSurvivalService survivalService;
    private final RoomNavigation navigation;
    private final ActorWorld world = new ActorWorld();
    private final Actor player;
    private final PhysicsSystem physicsSystem;
    private final IntentSystem intentSystem = new IntentSystem();
    private final CombatSystem combatSystem;
    private final RoomSimulationContext executionContext;
    private final DropRewards dropRewards;
    private float lastIntendedX;
    private float previousPlayerCenterX;
    private RoomLink requestedFrontTransition;

    RoomRuntime(MediaManager mediaManager, GameStatus gameStatus, RunState runState,
                PlacedRoom placement,
                float spawnX, float spawnY, PlayerInput playerInput) {
        this.health = runState.getToothHealth();
        this.runState = runState;
        this.room = placement.getRoom();
        this.placement = placement;
        this.gameStatus = gameStatus;
        this.mediaManager = mediaManager;
        navigation = placement.getRoom().getConnectors().size == 0 ? null : new RoomNavigation(placement);
        textureAtlas = mediaManager.get("data/game/game.atlas");
        collisionWorld = navigation == null ? new RoomCollisionWorld(room)
                : new NavigationCollisionWorld(placement, spawnX, spawnY);
        platformMap = new RoomPlatformMap(collisionWorld);
        physicsSystem = new PhysicsSystem(collisionWorld, new ActorContainment() {
            @Override
            public boolean contains(Actor actor, float x, float y, float width, float height) {
                if (actor.getComponent(PlayerComponent.class) != null
                        && collisionWorld instanceof NavigationCollisionWorld navigationWorld) {
                    return navigationWorld.containsRuntimePlayerBounds(x, y, width, height);
                }
                return collisionWorld.containsBounds(x, y, width, height);
            }

            @Override
            public boolean allowsBlockingCellOverlap(Actor actor, float x, float y, float width, float height,
                                                     int column, int row) {
                return actor.getComponent(PlayerComponent.class) != null
                        && collisionWorld instanceof NavigationCollisionWorld navigationWorld
                        && navigationWorld.allowsPlayerDoorCellOverlap(x, y, width, height, column, row);
            }
        }, world);
        bubbleTerrain = new BubbleTerrain(collisionWorld);
        roomCompletionService = new RoomCompletionService(room, world);
        survivalService = new RunSurvivalService(this, health);
        dropRewards = new DropRewards(placement, world, collisionWorld, bubbleTerrain, runState,
                mediaManager, textureAtlas);
        player = PlayerFactory.nyam(spawnX, spawnY, textureAtlas, mediaManager, runState);
        combatSystem = new CombatSystem(survivalService, defeated -> {
            EffectFactory.addDefeatedBody(world, defeated, player, textureAtlas);
            CreatureComponent creature = defeated.getComponent(CreatureComponent.class);
            if (creature != null && creature.getType() == CreatureType.DUMMY) {
                int index = creature.getLayoutSpawnIndex();
                spawnCreature(room.getLayout().getEnemies().get(index), index);
                return;
            }
            dropRewards.onDefeat(defeated, player);
        });
        executionContext = new RoomSimulationContext(room, collisionWorld, platformMap, world, combatSystem,
                player, playerInput);
        for (RoomAttractor focus : room.getAttractors()) {
            BubbleFactory.addFocus(world, focus);
        }
        for (RoomBubbleEmitter emitter : room.getBubbleEmitters()) {
            BubbleFactory.addEmitter(world, emitter, bubbleTerrain, textureAtlas);
        }
        TextureAtlas environment = mediaManager.get(runState.getCurrentFloor().getEnvironment().getAtlasPath());
        TextureAtlas park = mediaManager.get(EnvironmentTheme.PARK.getAtlasPath());
        long visualSeed = runState.getCurrentFloor().getSeed() * 31 + placement.getModuleX();
        visualSeed = visualSeed * 31 + placement.getModuleY();
        for (var block : room.getBreakableBlocks()) {
            if (!placement.isBlockDestroyed(block.id())) {
                world.add(PropFactory.breakableBlock(
                        room, block, visualSeed, environment, park, () -> placement.markBlockDestroyed(block.id())));
            }
        }
        for (var panel : room.getElectricPanels()) {
            world.add(PropFactory.electricPanel(room, panel, textureAtlas));
        }
        for (var glass : room.getGlass()) {
            world.add(PropFactory.glass(room, glass, visualSeed, textureAtlas));
        }
        for (var fire : room.getFires()) {
            world.add(PropFactory.fire(room, fire, textureAtlas, placement.fireState(fire),
                    state -> placement.setFireState(fire.id(), state)));
        }
        world.add(player);
        if (health.isDefeated()) survivalService.beginDefeat(player);
        loadEnemies();
        dropRewards.restore(placement.getState());
        roomCompletionService.update();
    }

    public void update(float deltaTime) {
        executionContext.runInRoom(() -> simulate(deltaTime));
    }

    private void simulate(float deltaTime) {
        if (health.isDefeated()) {
            PlayerRenderer renderer = player.getComponent(PlayerRenderer.class);
            if (renderer != null) renderer.update(deltaTime, player);
            combatSystem.update(world);
            world.cleanup();
            survivalService.updateDefeat(deltaTime);
            return;
        }
        world.update(deltaTime);
        if (RoomSimulationContext.currentPlayerInput().placeSoda) placeSoda();
        intentSystem.apply(world, deltaTime);
        lastIntendedX = player.getIntentComponent().getIntent().horizontal;
        var playerBounds = player.getCollision().bounds;
        previousPlayerCenterX = playerBounds.x + playerBounds.width / 2f;
        physicsSystem.update(deltaTime);
        player.getComponent(PlayerShotController.class).resolvePendingAttack();
        combatSystem.update(world);
        world.cleanup();
        if (health.isDefeated()) return;
        roomCompletionService.update();
    }

    void renderEntities(SpriteBatch batch) {
        world.render(batch, physicsSystem.getPortals());
    }

    RoomPlatformMap getPlatformMap() { return platformMap; }
    AirNavigation getAirNavigation() { return executionContext.getAirNavigation(); }

    boolean hasNavigation() { return navigation != null; }
    ActorWorld getWorld() { return world; }
    PhysicsSystem getPhysicsSystem() { return physicsSystem; }
    Actor getPlayer() { return player; }

    int spawnPickup(int id) { return dropRewards.spawnPickup(id, player); }

    private void placeSoda() {
        if (health.isDefeated() || !player.getCollision().active || runState.getSodaCount() == 0
                || physicsSystem.getPortals().isInTransit(player)) return;
        var sodaTerrain = TerrainCollisionProfile.FULL_CELL.view(collisionWorld);
        var bounds = player.getCollision().bounds;
        float centerX = bounds.x + (bounds.width - SODA_BODY_WIDTH) / 2;
        float y = bounds.y;
        if (!TerrainQueries.isAreaClear(sodaTerrain, centerX, y, SODA_BODY_WIDTH, SODA_BODY_HEIGHT)) return;

        boolean facingLeft = player.getIntentComponent().getIntent().facing == DirectionType.LEFT;
        float direction = facingLeft ? -1 : 1;
        float offset = (bounds.width + SODA_BODY_WIDTH) / 2;
        float x = centerX + direction * offset;
        if (!TerrainQueries.isAreaClear(sodaTerrain, Math.min(centerX, x), y,
                SODA_BODY_WIDTH + offset, SODA_BODY_HEIGHT)) {
            // Near a wall, place as far forward as clearance permits, without crossing it.
            float clear = 0, blocked = offset;
            for (int i = 0; i < 8; i++) {
                float distance = (clear + blocked) / 2;
                float left = Math.min(centerX, centerX + direction * distance);
                if (TerrainQueries.isAreaClear(sodaTerrain, left, y,
                        SODA_BODY_WIDTH + distance, SODA_BODY_HEIGHT)) clear = distance;
                else blocked = distance;
            }
            x = centerX + direction * clear;
        }
        world.add(SodaFactory.create(x, y, textureAtlas, mediaManager));
        runState.spendSoda();
    }

    int destroyBlocks() {
        int[] destroyed = {0};
        executionContext.runInRoom(() -> {
            for (int i = 0; i < world.getActors().size; i++) {
                Actor actor = world.getActors().get(i);
                var block = actor.getComponent(BreakableComponent.class);
                if (block != null && block.destroy(actor)) destroyed[0]++;
            }
            world.cleanup();
        });
        return destroyed[0];
    }

    int killAll() {
        int defeated = 0;
        for (Actor actor : world.getActors()) {
            if (!actor.getLifecycle().isActive()) continue;
            if (actor.getComponent(CreatureComponent.class) != null) {
                CombatComponent combat = actor.getComponent(CombatComponent.class);
                if (combat != null && combat.requestDefeat(null)) defeated++;
            }
            BubbleComponent bubble = actor.getComponent(BubbleComponent.class);
            if (bubble != null) bubble.requestBurst(actor);
        }
        return defeated;
    }

    public void dispose() {
        world.clear();
    }

    private void loadEnemies() {
        if (room == null || room.getLayout() == null) {
            return;
        }
        for (int i = 0; i < room.getLayout().getEnemies().size; i++) {
            RoomEnemySpawn spawn = room.getLayout().getEnemies().get(i);
            if (room.isCombatCleared() && spawn.getType().getRoomRole() == RoomRole.ENEMY) continue;
            spawnCreature(spawn, i);
        }
    }

    private void spawnCreature(RoomEnemySpawn spawn, int layoutIndex) {
        float tileSize = room.getTileSize();
        world.add(CreatureFactory.create(spawn.getType(),
                (spawn.getX() + 1) * tileSize, (spawn.getY() + 1) * tileSize, layoutIndex, spawn.getFacing(),
                collisionWorld, world, textureAtlas));
    }

    RoomInstance getCurrentRoom() { return room; }
    MediaManager getMediaManager() { return mediaManager; }
    GameStatus getGameStatus() { return gameStatus; }

    public void saveRoomState() {
        physicsSystem.getPortals().finishForSave();
        placement.setState(dropRewards.snapshot());
    }

    void interact() {
        if (health.isDefeated() || !player.getCollision().active) return;
        if (physicsSystem.getPortals().tryInteract(player)) return;
        if (navigation != null) {
            requestedFrontTransition = navigation.findFrontTransition(player.getCollision().bounds);
        }
    }

    public RoomLink findNavigationTransition() {
        RoomLink front = requestedFrontTransition;
        requestedFrontTransition = null;
        if (navigation == null || health.isDefeated()
                || physicsSystem.getPortals().isInTransit(player)) return null;
        return front != null ? front
                : navigation.findLateralTransition(player.getCollision().bounds, previousPlayerCenterX, lastIntendedX);
    }
}
