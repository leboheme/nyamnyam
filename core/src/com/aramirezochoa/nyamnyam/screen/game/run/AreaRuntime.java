package com.aramirezochoa.nyamnyam.screen.game.run;

import com.aramirezochoa.nyamnyam.media.MediaManager;
import com.aramirezochoa.nyamnyam.screen.game.core.RoomCollisionWorld;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomEnemySpawn;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomBubbleEmitter;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomAttractor;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomInstance;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.PlayerInput;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.*;
import com.aramirezochoa.nyamnyam.screen.game.status.GameStatus;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.math.Matrix4;

/** Owns the actor simulation for one area of the visible room. */
final class AreaRuntime {

    private final ToothHealth health;
    private final RoomInstance room;
    private final PlacedArea placement;
    private final GameStatus gameStatus;
    private final MediaManager mediaManager;
    private final TextureAtlas textureAtlas;
    private final RoomCompletionService roomCompletionService;
    private final RoomCollisionWorld collisionWorld;
    private final BubbleTerrain bubbleTerrain;
    private final RunSurvivalService survivalService;
    private final RoomNavigation navigation;
    private final RuntimeWorld runtimeWorld = new RuntimeWorld();
    private RuntimeActor runtimePlayer;
    private final RuntimePhysicsSystem runtimePhysicsSystem;
    private final RuntimeIntentSystem runtimeIntentSystem = new RuntimeIntentSystem();
    private final RuntimeCombatSystem runtimeCombatSystem;
    private final RuntimeDropRewards dropRewards;
    private RuntimePlayerFireController runtimePlayerFireController;
    private float lastIntendedX;
    private float previousPlayerCenterX;

    AreaRuntime(MediaManager mediaManager, GameStatus gameStatus, ToothHealth health,
                PlacedArea placement,
                float spawnX, float spawnY, boolean withPlayer, PlayerInput playerInput) {
        this.health = health;
        this.room = placement.getRoom();
        this.placement = placement;
        this.gameStatus = gameStatus;
        this.mediaManager = mediaManager;
        navigation = placement.getRoom().getConnectors().size == 0 ? null : new RoomNavigation(placement);
        textureAtlas = mediaManager.get("data/game/game.atlas");
        collisionWorld = navigation == null ? new RoomCollisionWorld(room)
                : new NavigationCollisionWorld(placement);
        runtimePhysicsSystem = new RuntimePhysicsSystem(collisionWorld, (actor, x, y, width, height) -> {
            if (actor.getComponent(RuntimePlayerComponent.class) != null
                    && collisionWorld instanceof NavigationCollisionWorld) {
                return ((NavigationCollisionWorld) collisionWorld)
                        .containsRuntimePlayerBounds(x, y, width, height);
            }
            return collisionWorld.containsBounds(x, y, width, height);
        }, runtimeWorld);
        bubbleTerrain = new BubbleTerrain(collisionWorld);
        roomCompletionService = new RoomCompletionService(room, runtimeWorld);
        survivalService = new RunSurvivalService(this, health);
        dropRewards = new RuntimeDropRewards(placement, runtimeWorld, collisionWorld, bubbleTerrain, health,
                mediaManager, textureAtlas);
        runtimeCombatSystem = new RuntimeCombatSystem(survivalService,
                defeated -> dropRewards.onDefeat(defeated, runtimePlayer));
        for (RoomAttractor focus : room.getAttractors()) {
            RuntimeBubbleFocus.addTo(runtimeWorld, focus);
        }
        for (RoomBubbleEmitter emitter : room.getBubbleEmitters()) {
            RuntimeBubbleEmitter.addTo(runtimeWorld, emitter, bubbleTerrain,
                    runtimePhysicsSystem.getPortals(), textureAtlas);
        }
        if (withPlayer) {
            runtimePlayer = RuntimePlayerFactory.nyam(spawnX, spawnY, playerInput, textureAtlas, mediaManager);
            runtimePlayerFireController = new RuntimePlayerFireController(runtimeWorld,
                    bubbleTerrain, runtimePhysicsSystem.getPortals(), textureAtlas, mediaManager);
            RuntimeActorBehavior.attach(runtimePlayer, runtimePlayerFireController);
            runtimeWorld.add(runtimePlayer);
        }
        if (runtimePlayer != null && health.isDefeated()) survivalService.beginDefeat(runtimePlayer);
        loadEnemies();
        dropRewards.restore(placement.getState());
        roomCompletionService.update();
    }

    public void update(float deltaTime) {
        RuntimeExecutionContext.runInRoom(room, () -> simulate(deltaTime));
    }

    private void simulate(float deltaTime) {
        if (health.isDefeated()) {
            if (runtimePlayer != null) {
                RuntimePlayerRenderer renderer = runtimePlayer.getComponent(RuntimePlayerRenderer.class);
                if (renderer != null) renderer.update(deltaTime, runtimePlayer);
            }
            runtimeCombatSystem.update(runtimeWorld, deltaTime);
            runtimeWorld.cleanup();
            if (runtimePlayer != null) survivalService.updateDefeat(deltaTime);
            return;
        }
        if (runtimePlayer != null) {
            previousPlayerCenterX = runtimePlayer.getCollision().bounds.x
                    + runtimePlayer.getCollision().bounds.width / 2f;
        }
        runtimeWorld.update(deltaTime);
        runtimeIntentSystem.apply(runtimeWorld);
        if (runtimePlayer != null) lastIntendedX = runtimePlayer.getIntentComponent().getIntent().horizontal;
        runtimePhysicsSystem.update(deltaTime);
        runtimeCombatSystem.update(runtimeWorld, deltaTime);
        runtimeWorld.cleanup();
        if (health.isDefeated()) return;
        roomCompletionService.update();
    }

    void renderEntities(SpriteBatch batch, Matrix4 projection) {
        runtimeWorld.render(batch, runtimePhysicsSystem.getPortals());
        runtimeCombatSystem.render(projection);
    }

    boolean hasNavigation() { return navigation != null; }
    RuntimeWorld getRuntimeWorld() { return runtimeWorld; }
    RuntimePhysicsSystem getRuntimePhysicsSystem() { return runtimePhysicsSystem; }
    RuntimeActor getRuntimePlayer() { return runtimePlayer; }

    int spawnPickup(int id) { return dropRewards.spawnPickup(id, runtimePlayer); }

    int defeatAllEnemies() {
        int defeated = 0;
        for (RuntimeActor actor : runtimeWorld.getActors()) {
            if (!actor.getLifecycle().isActive()) continue;
            RuntimeCreatureComponent creature = actor.getComponent(RuntimeCreatureComponent.class);
            RuntimeCombatComponent combat = actor.getComponent(RuntimeCombatComponent.class);
            if (creature != null && creature.getRoomRole() == RoomRole.ENEMY
                    && combat != null && combat.receiveHit(null)) defeated++;
        }
        return defeated;
    }

    public void dispose() {
        runtimeWorld.clear();
        dropRewards.dispose();
        runtimeCombatSystem.dispose();
    }

    private void loadEnemies() {
        if (room == null || room.getLayout() == null) {
            return;
        }
        int tileSize = room.getTileSize();
        for (int i = 0; i < room.getLayout().getEnemies().size; i++) {
            RoomEnemySpawn spawn = room.getLayout().getEnemies().get(i);
            if (room.isCombatCleared() && spawn.getType().getRoomRole() == RoomRole.ENEMY) continue;
            runtimeWorld.add(RuntimeCreatureFactory.create(spawn.getType(),
                    (spawn.getX() + 1) * tileSize, (spawn.getY() + 1) * tileSize, i, spawn.getFacing(),
                    collisionWorld, runtimeWorld, runtimeCombatSystem, textureAtlas));
        }
    }

    RoomInstance getCurrentRoom() { return room; }
    MediaManager getMediaManager() { return mediaManager; }
    GameStatus getGameStatus() { return gameStatus; }

    boolean transferRuntimePlayerTo(AreaRuntime destination) {
        if (runtimePlayer == null || destination.runtimePlayer != null) return false;
        RuntimeActor player = runtimePhysicsSystem.getPortals().completePlayerTransfer();
        if (player == null) return false;
        runtimeWorld.transferTo(player, destination.runtimeWorld);
        runtimePlayer = null;
        destination.runtimePlayer = player;
        destination.runtimePlayerFireController = runtimePlayerFireController;
        runtimePlayerFireController = null;
        destination.runtimePlayerFireController.enterArea(destination.runtimeWorld,
                destination.bubbleTerrain, destination.runtimePhysicsSystem.getPortals(),
                destination.textureAtlas, destination.mediaManager);
        return true;
    }

    public void saveRoomState() {
        runtimePhysicsSystem.getPortals().finishForSave();
        placement.setState(dropRewards.snapshot());
    }

    public RoomLink findNavigationTransition() {
        return navigation == null || runtimePlayer == null || health.isDefeated()
                ? null : navigation.findTransition(runtimePlayer.getCollision().bounds,
                        previousPlayerCenterX, lastIntendedX);
    }
}
