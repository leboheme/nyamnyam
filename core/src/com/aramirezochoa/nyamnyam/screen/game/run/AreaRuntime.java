package com.aramirezochoa.nyamnyam.screen.game.run;

import com.aramirezochoa.nyamnyam.Constant;
import com.aramirezochoa.nyamnyam.media.MediaManager;
import com.aramirezochoa.nyamnyam.screen.game.core.CollisionWorld;
import com.aramirezochoa.nyamnyam.screen.game.core.EntityWorld;
import com.aramirezochoa.nyamnyam.screen.game.core.GameplayContext;
import com.aramirezochoa.nyamnyam.screen.game.core.RoomCollisionWorld;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.avatar.Avatar;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.avatar.enemy.Enemy;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.avatar.main.MainAvatar;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.meal.Meal;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.projectile.Projectile;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.projectile.ProjectileType;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.state.EntityStateFactory;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.state.meal.common.RaiseType;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomEnemySpawn;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomBubbleEmitter;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomAttractor;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomInstance;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.PlayerInput;
import com.aramirezochoa.nyamnyam.screen.game.run.creature.CreatureType;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.*;
import com.aramirezochoa.nyamnyam.screen.game.status.GameStatus;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.viewport.Viewport;

/** Local gameplay context and simulation for one area of the visible room. */
public class AreaRuntime implements GameplayContext {

    private final ToothHealth health;
    private final RoomInstance room;
    private final PlacedArea placement;
    private final GameStatus gameStatus;
    private final MediaManager mediaManager;
    private final TextureAtlas textureAtlas;
    private final EntityWorld entityWorld = new EntityWorld();
    private final RoomCompletionService roomCompletionService;
    private final Array<Constant.Coordinates> leftGuide = new Array<Constant.Coordinates>();
    private final Array<Constant.Coordinates> rightGuide = new Array<Constant.Coordinates>();
    private final RoomCollisionWorld collisionWorld;
    private final RunPhysicsSystem physicsSystem;
    private final BubbleAttractionService bubbleAttractionService;
    private final BubbleTerrain bubbleTerrain;
    private final RoomPortalService portalService;
    private final RunCombatService combatService;
    private final RunDropService dropService;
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
    private long nextEntityId;

    AreaRuntime(MediaManager mediaManager, GameStatus gameStatus, ToothHealth health,
                PlacedArea placement, Viewport viewport,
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
        bubbleAttractionService = new BubbleAttractionService(room);
        portalService = new RoomPortalService(room, bubbleTerrain, viewport);
        physicsSystem = new RunPhysicsSystem(collisionWorld, portalService);
        combatService = new RunCombatService(this);
        roomCompletionService = new RoomCompletionService(room, runtimeWorld);
        dropService = new RunDropService(this);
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
        if (entityWorld.getMainAvatar() != null) {
            entityWorld.getMainAvatar().free();
            entityWorld.setMainAvatar(null);
        }
        dropService.dispose();
        combatService.dispose();
        entityWorld.clear();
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
            CreatureType creatureType = CreatureType.fromAuthoredType(spawn.getType());
            if (creatureType != null) {
                if (room.isCombatCleared() && creatureType.getRoomRole() == RoomRole.ENEMY) continue;
                runtimeWorld.add(RuntimeCreatureFactory.walker(
                        (spawn.getX() + 1) * tileSize, (spawn.getY() + 1) * tileSize, i, spawn.getFacing(),
                        collisionWorld, runtimeWorld, runtimeCombatSystem, textureAtlas));
                continue;
            }
            if (room.isCombatCleared()) continue;
            // Unsupported creatures are intentionally absent until their actor behavior is redesigned.
        }
    }

    @Override public TextureAtlas getTextureAtlas() { return textureAtlas; }
    @Override public MediaManager getMediaManager() { return mediaManager; }
    @Override public GameStatus getGameStatus() { return gameStatus; }
    @Override public EntityWorld getEntityWorld() { return entityWorld; }
    @Override public CollisionWorld getCollisionWorld() { return collisionWorld; }
    public ToothHealth getToothHealth() { return health; }
    public RunSurvivalService getSurvivalService() { return survivalService; }
    @Override public RunDropService getDropService() { return dropService; }
    @Override public RunCombatService getCombatService() { return combatService; }
    @Override public void addEnemy(Enemy enemy) {
        entityWorld.addEnemy(enemy);
    }
    @Override public void addMeal(Meal meal) { entityWorld.addMeal(meal); }
    @Override public void addProjectile(Projectile projectile) {
        if (projectile.getType() == ProjectileType.BEAM
                && !bubbleTerrain.canOccupy(projectile.position.x, projectile.position.y,
                        projectile.dimension.x, projectile.dimension.y)) {
            // A shot with no room for its full footprint bursts where it was fired.
            projectile.setEnabled(false);
            projectile.setCurrentState(EntityStateFactory.explode(projectile, false));
        }
        entityWorld.addProjectile(projectile);
    }
    @Override public void addPet(Avatar avatar) { entityWorld.addPet(avatar); }
    @Override public void mainAvatarDead() { }
    @Override public void notifyMessage(String message, float x, float y) { }
    @Override public int getAutomaticAirMode() { return 0; }
    @Override public RaiseType getBubbleRaiseType() { return RaiseType.STATIC; }
    @Override public BubbleAttractionService getBubbleAttractionService() { return bubbleAttractionService; }
    @Override public long nextEntityId() { return nextEntityId++; }
    @Override public Array<Constant.Coordinates> getLeftGuide() { return leftGuide; }
    @Override public Array<Constant.Coordinates> getRightGuide() { return rightGuide; }

    @Override public RoomPortalService getPortalService() { return portalService; }

    public RoomInstance getCurrentRoom() { return room; }

    public BubbleTerrain getBubbleTerrain() { return bubbleTerrain; }

    public MainAvatar getMainAvatar() {
        return entityWorld.getMainAvatar();
    }

    boolean claimEnemyReward(CombatResident resident) {
        return placement.claimEnemyReward(resident.getLayoutSpawnIndex());
    }

    boolean transferPlayerTo(AreaRuntime destination) {
        if (getMainAvatar() == null || destination.getMainAvatar() != null) return false;
        MainAvatar player = portalService.completePlayerTransfer();
        if (player == null) return false;
        entityWorld.setMainAvatar(null);
        player.moveToContext(destination);
        destination.entityWorld.setMainAvatar(player);
        return true;
    }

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
