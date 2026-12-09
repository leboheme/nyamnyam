package com.aramirezochoa.nyamnyam.screen.game.run;

import com.aramirezochoa.nyamnyam.media.MediaManager;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomAttractor;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomBubbleEmitter;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomCollisionWorld;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomEnemySpawn;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomInstance;
import com.aramirezochoa.nyamnyam.screen.game.room.terrain.RoomPlatformMap;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.PlayerInput;
import com.aramirezochoa.nyamnyam.screen.game.run.creatures.CreatureType;
import com.aramirezochoa.nyamnyam.screen.game.run.creatures.RuntimeCreatureComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.creatures.RuntimeCreatureFactory;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.*;
import com.aramirezochoa.nyamnyam.screen.game.status.GameStatus;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;

/** Owns the actor simulation for one area of the visible room. */
final class RoomRuntime {

    private final ToothHealth health;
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
    private final RuntimeWorld runtimeWorld = new RuntimeWorld();
    private final RuntimeActor runtimePlayer;
    private final RuntimePhysicsSystem runtimePhysicsSystem;
    private final RuntimeIntentSystem runtimeIntentSystem = new RuntimeIntentSystem();
    private final RuntimeCombatSystem runtimeCombatSystem;
    private final RuntimeExecutionContext executionContext;
    private final RuntimeDropRewards dropRewards;
    private float lastIntendedX;
    private float previousPlayerCenterX;
    private RoomLink requestedFrontTransition;

    RoomRuntime(MediaManager mediaManager, GameStatus gameStatus, RunState runState,
                PlacedRoom placement,
                float spawnX, float spawnY, PlayerInput playerInput) {
        this.health = runState.getToothHealth();
        this.room = placement.getRoom();
        this.placement = placement;
        this.gameStatus = gameStatus;
        this.mediaManager = mediaManager;
        navigation = placement.getRoom().getConnectors().size == 0 ? null : new RoomNavigation(placement);
        textureAtlas = mediaManager.get("data/game/game.atlas");
        collisionWorld = navigation == null ? new RoomCollisionWorld(room)
                : new NavigationCollisionWorld(placement);
        platformMap = new RoomPlatformMap(collisionWorld);
        runtimePhysicsSystem = new RuntimePhysicsSystem(collisionWorld, new RuntimeContainment() {
            @Override
            public boolean contains(RuntimeActor actor, float x, float y, float width, float height) {
                if (actor.getComponent(RuntimePlayerComponent.class) != null
                        && collisionWorld instanceof NavigationCollisionWorld navigationWorld) {
                    return navigationWorld.containsRuntimePlayerBounds(x, y, width, height);
                }
                return collisionWorld.containsBounds(x, y, width, height);
            }

            @Override
            public boolean allowsBlockingCellOverlap(RuntimeActor actor, float x, float y, float width, float height,
                                                     int column, int row) {
                return actor.getComponent(RuntimePlayerComponent.class) != null
                        && collisionWorld instanceof NavigationCollisionWorld navigationWorld
                        && navigationWorld.allowsPlayerDoorCellOverlap(x, y, width, height, column, row);
            }
        }, runtimeWorld);
        bubbleTerrain = new BubbleTerrain(collisionWorld);
        roomCompletionService = new RoomCompletionService(room, runtimeWorld);
        survivalService = new RunSurvivalService(this, health);
        dropRewards = new RuntimeDropRewards(placement, runtimeWorld, collisionWorld, bubbleTerrain, health,
                mediaManager, textureAtlas);
        runtimePlayer = RuntimePlayerFactory.nyam(spawnX, spawnY, textureAtlas, mediaManager, runState.getCharacterStats());
        runtimeCombatSystem = new RuntimeCombatSystem(survivalService, defeated -> {
            RuntimeEffectFactory.addDefeatedBody(runtimeWorld, defeated, runtimePlayer, textureAtlas);
            RuntimeCreatureComponent creature = defeated.getComponent(RuntimeCreatureComponent.class);
            if (creature != null && creature.getType() == CreatureType.DUMMY) {
                int index = creature.getLayoutSpawnIndex();
                spawnCreature(room.getLayout().getEnemies().get(index), index);
                return;
            }
            dropRewards.onDefeat(defeated, runtimePlayer);
        });
        executionContext = new RuntimeExecutionContext(room, collisionWorld, platformMap, runtimeWorld, runtimeCombatSystem,
                playerInput);
        for (RoomAttractor focus : room.getAttractors()) {
            RuntimeBubbleFactory.addFocus(runtimeWorld, focus);
        }
        for (RoomBubbleEmitter emitter : room.getBubbleEmitters()) {
            RuntimeBubbleFactory.addEmitter(runtimeWorld, emitter, bubbleTerrain, textureAtlas);
        }
        runtimeWorld.add(runtimePlayer);
        if (health.isDefeated()) survivalService.beginDefeat(runtimePlayer);
        loadEnemies();
        dropRewards.restore(placement.getState());
        roomCompletionService.update();
    }

    public void update(float deltaTime) {
        executionContext.runInRoom(() -> simulate(deltaTime));
    }

    private void simulate(float deltaTime) {
        if (health.isDefeated()) {
            RuntimePlayerRenderer renderer = runtimePlayer.getComponent(RuntimePlayerRenderer.class);
            if (renderer != null) renderer.update(deltaTime, runtimePlayer);
            runtimeCombatSystem.update(runtimeWorld);
            runtimeWorld.cleanup();
            survivalService.updateDefeat(deltaTime);
            return;
        }
        runtimeWorld.update(deltaTime);
        runtimeIntentSystem.apply(runtimeWorld);
        lastIntendedX = runtimePlayer.getIntentComponent().getIntent().horizontal;
        var playerBounds = runtimePlayer.getCollision().bounds;
        previousPlayerCenterX = playerBounds.x + playerBounds.width / 2f;
        runtimePhysicsSystem.update(deltaTime);
        runtimePlayer.getComponent(RuntimePlayerBiteController.class).resolvePendingAttack();
        runtimeCombatSystem.update(runtimeWorld);
        runtimeWorld.cleanup();
        if (health.isDefeated()) return;
        roomCompletionService.update();
    }

    void renderEntities(SpriteBatch batch) {
        runtimeWorld.render(batch, runtimePhysicsSystem.getPortals());
    }

    RoomPlatformMap getPlatformMap() { return platformMap; }

    boolean hasNavigation() { return navigation != null; }
    RuntimeWorld getRuntimeWorld() { return runtimeWorld; }
    RuntimePhysicsSystem getRuntimePhysicsSystem() { return runtimePhysicsSystem; }
    RuntimeActor getRuntimePlayer() { return runtimePlayer; }

    int spawnPickup(int id) { return dropRewards.spawnPickup(id, runtimePlayer); }

    int stunAllCreatures() {
        int stunned = 0;
        for (RuntimeActor actor : runtimeWorld.getActors()) {
            if (runtimeCombatSystem.stun(runtimePlayer, actor, PrototypeBalance.DEBUG_STUN_SECONDS)) stunned++;
        }
        return stunned;
    }

    int killAll() {
        int defeated = 0;
        for (RuntimeActor actor : runtimeWorld.getActors()) {
            if (!actor.getLifecycle().isActive()) continue;
            if (actor.getComponent(RuntimeCreatureComponent.class) != null) {
                RuntimeCombatComponent combat = actor.getComponent(RuntimeCombatComponent.class);
                if (combat != null && combat.requestDefeat(null)) defeated++;
            }
            RuntimeBubbleComponent bubble = actor.getComponent(RuntimeBubbleComponent.class);
            if (bubble != null) bubble.requestBurst(actor);
        }
        return defeated;
    }

    public void dispose() {
        runtimeWorld.clear();
        dropRewards.dispose();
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
        int tileSize = room.getTileSize();
        runtimeWorld.add(RuntimeCreatureFactory.create(spawn.getType(),
                (spawn.getX() + 1) * tileSize, (spawn.getY() + 1) * tileSize, layoutIndex, spawn.getFacing(),
                collisionWorld, runtimeWorld, textureAtlas));
    }

    RoomInstance getCurrentRoom() { return room; }
    MediaManager getMediaManager() { return mediaManager; }
    GameStatus getGameStatus() { return gameStatus; }

    public void saveRoomState() {
        runtimePhysicsSystem.getPortals().finishForSave();
        placement.setState(dropRewards.snapshot());
    }

    void interact() {
        if (health.isDefeated() || !runtimePlayer.getCollision().active) return;
        if (runtimePhysicsSystem.getPortals().tryInteract(runtimePlayer)) return;
        if (navigation != null) {
            requestedFrontTransition = navigation.findFrontTransition(runtimePlayer.getCollision().bounds);
        }
    }

    public RoomLink findNavigationTransition() {
        RoomLink front = requestedFrontTransition;
        requestedFrontTransition = null;
        if (navigation == null || health.isDefeated()
                || runtimePhysicsSystem.getPortals().isInTransit(runtimePlayer)) return null;
        return front != null ? front
                : navigation.findLateralTransition(runtimePlayer.getCollision().bounds, previousPlayerCenterX, lastIntendedX);
    }
}
