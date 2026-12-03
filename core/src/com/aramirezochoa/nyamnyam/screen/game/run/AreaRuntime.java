package com.aramirezochoa.nyamnyam.screen.game.run;

import com.aramirezochoa.nyamnyam.Constant;
import com.aramirezochoa.nyamnyam.DataManager;
import com.aramirezochoa.nyamnyam.media.MediaManager;
import com.aramirezochoa.nyamnyam.screen.game.core.CollisionWorld;
import com.aramirezochoa.nyamnyam.screen.game.core.EntityWorld;
import com.aramirezochoa.nyamnyam.screen.game.core.GameplayContext;
import com.aramirezochoa.nyamnyam.screen.game.core.RoomCollisionWorld;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.EntityFactory;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.avatar.Avatar;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.avatar.enemy.Enemy;
import com.aramirezochoa.nyamnyam.screen.game.run.creature.Creature;
import com.aramirezochoa.nyamnyam.screen.game.run.creature.CreatureType;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimePhysicsSystem;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeWorld;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeIntentSystem;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeCombatSystem;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeCreatureFactory;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimePlayerFactory;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeActor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimePlayerComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimePlayerMotor;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.PlayerInput;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.avatar.main.MainAvatar;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.avatar.types.DirectionType;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.meal.Meal;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.meal.MealType;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.projectile.Projectile;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.projectile.ProjectileType;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.state.EntityStateFactory;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.state.meal.common.RaiseType;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.state.avatar.main.MainAvatarStateFactory;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomEnemySpawn;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomInstance;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomMealSpawn;
import com.aramirezochoa.nyamnyam.screen.game.status.GameStatus;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.utils.viewport.Viewport;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.utils.Array;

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
    private final CollisionWorld collisionWorld;
    private final RunPhysicsSystem physicsSystem;
    private final BubbleAttractionService bubbleAttractionService;
    private final BubbleContactSystem bubbleContactSystem;
    private final BubbleTerrain bubbleTerrain;
    private final RoomPortalService portalService;
    private final RoomBubbleEmitterService bubbleEmitterService;
    private final RunCombatService combatService;
    private final RunDropService dropService;
    private final RunSurvivalService survivalService;
    private final RoomNavigation navigation;
    private final RuntimeWorld runtimeWorld = new RuntimeWorld();
    private RuntimeActor runtimePlayer;
    private final RuntimePhysicsSystem runtimePhysicsSystem;
    private final RuntimeIntentSystem runtimeIntentSystem = new RuntimeIntentSystem();
    private final RuntimeCombatSystem runtimeCombatSystem = new RuntimeCombatSystem();
    private final float spawnX;
    private final float spawnY;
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
        this.spawnX = spawnX;
        this.spawnY = spawnY;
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
        }, room);
        bubbleTerrain = new BubbleTerrain(collisionWorld);
        portalService = new RoomPortalService(room, bubbleTerrain, viewport);
        physicsSystem = new RunPhysicsSystem(collisionWorld, portalService);
        bubbleContactSystem = new BubbleContactSystem(bubbleTerrain);
        combatService = new RunCombatService(this);
        roomCompletionService = new RoomCompletionService(room, entityWorld, combatService, runtimeWorld);
        dropService = new RunDropService(this);
        survivalService = new RunSurvivalService(this, health);
        bubbleAttractionService = new BubbleAttractionService(room);
        bubbleEmitterService = new RoomBubbleEmitterService(this);
        if (withPlayer) runtimePlayer = runtimeWorld.add(
                RuntimePlayerFactory.nyam(spawnX, spawnY, playerInput, room, textureAtlas));
        loadEnemies();
        loadMeals(placement.getState() != null);
        if (placement.getState() != null) placement.getState().restore(this);
        roomCompletionService.update();
    }

    public void update(float deltaTime) {
        if (health.isDefeated()) {
            if (getMainAvatar() != null) getMainAvatar().update(deltaTime);
            dropService.update(deltaTime);
            combatService.update(deltaTime);
            physicsSystem.update(entityWorld, dropService.getPickups(), deltaTime, false);
            if (getMainAvatar() != null) survivalService.updateDefeat(deltaTime);
            return;
        }
        MainAvatar player = entityWorld.getMainAvatar();
        boolean jumpRequested = player != null && player.consumeJumpRequest();
        if (player != null) player.updateRoomInput(room, jumpRequested);
        float intendedX = player == null ? 0 : player.velocity.x;
        float intendedY = player == null ? 0 : player.velocity.y;
        lastIntendedX = intendedX;
        if (runtimePlayer != null) {
            previousPlayerCenterX = runtimePlayer.getCollision().bounds.x
                    + runtimePlayer.getCollision().bounds.width / 2f;
        }
        bubbleEmitterService.update(deltaTime);
        entityWorld.update(deltaTime);
        runtimeWorld.update(deltaTime);
        runtimeIntentSystem.apply(runtimeWorld);
        if (runtimePlayer != null) lastIntendedX = runtimePlayer.getIntentComponent().getIntent().horizontal;
        runtimePhysicsSystem.update(runtimeWorld, deltaTime);
        runtimeCombatSystem.update(runtimeWorld);
        runtimeWorld.cleanup();
        if (health.isDefeated()) return;
        dropService.update(deltaTime);
        physicsSystem.update(entityWorld, dropService.getPickups(), deltaTime, true);
        bubbleContactSystem.update(entityWorld, deltaTime, jumpRequested, intendedX, intendedY);
        combatService.update(deltaTime);
        roomCompletionService.update();
    }

    void renderEntities(SpriteBatch batch, Matrix4 projection) {
        entityWorld.render(batch);
        runtimeWorld.render(batch, runtimePhysicsSystem.getPortals());
        combatService.render(batch);
        dropService.render(batch);
        dropService.renderPickups(projection);
    }

    boolean hasNavigation() { return navigation != null; }
    RuntimeWorld getRuntimeWorld() { return runtimeWorld; }
    RuntimePhysicsSystem getRuntimePhysicsSystem() { return runtimePhysicsSystem; }
    RuntimeActor getRuntimePlayer() { return runtimePlayer; }

    public void dispose() {
        if (entityWorld.getMainAvatar() != null) {
            entityWorld.getMainAvatar().free();
            entityWorld.setMainAvatar(null);
        }
        dropService.dispose();
        combatService.dispose();
        entityWorld.clear();
        runtimeWorld.clear();
    }

    private void loadMainAvatar() {
        MainAvatar avatar = EntityFactory.mainAvatar(DataManager.INSTANCE.getCurrentCharacter(),
                spawnX, spawnY,
                DirectionType.RIGHT, this);
        entityWorld.setMainAvatar(avatar);
        // JSON room entry starts playable and vulnerable, without the legacy spawn delay/blink.
        avatar.setCurrentState(MainAvatarStateFactory.idle(avatar));
        avatar.spawnTimer = -1;
        // Debug room loading preserves a defeated run; only an explicit restart restores health.
        if (health.isDefeated()) survivalService.beginDefeat(avatar);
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
                        (spawn.getX() + 1) * tileSize, (spawn.getY() + 1) * tileSize,
                        collisionWorld, runtimeWorld, textureAtlas));
                continue;
            }
            if (room.isCombatCleared()) continue;
            Enemy enemy = EntityFactory.enemy(spawn.getType(),
                    (spawn.getX() + 1) * tileSize, (spawn.getY() + 1) * tileSize,
                    spawn.getFacing(), this);
            enemy.setLayoutSpawnIndex(i);
            addEnemy(enemy);
        }
    }

    private void loadMeals(boolean restoring) {
        if (room == null || room.getLayout() == null) {
            return;
        }
        int tileSize = room.getTileSize();
        for (int i = 0; i < room.getLayout().getMeals().size; i++) {
            RoomMealSpawn spawn = room.getLayout().getMeals().get(i);
            float x = (spawn.getX() + 1) * tileSize;
            float y = (spawn.getY() + 1) * tileSize;
            MealType type = spawn.getType();
            if (restoring && (type.isFruit() || type.isVerdure())) continue;
            Meal meal;
            if (type.isBoost()) {
                meal = EntityFactory.boost(x, y, type, this, spawn.isExpiring());
            } else if (type.isFruit()) {
                meal = EntityFactory.fruit(x, y, type, this);
            } else {
                meal = EntityFactory.verdure(x, y, type, this);
            }
            if (type.isFruit() || type.isVerdure()) dropService.prepareFood(meal);
            entityWorld.addMeal(meal);
        }
    }

    @Override public TextureAtlas getTextureAtlas() { return textureAtlas; }
    @Override public MediaManager getMediaManager() { return mediaManager; }
    @Override public GameStatus getGameStatus() { return gameStatus; }
    @Override public EntityWorld getEntityWorld() { return entityWorld; }
    @Override public CollisionWorld getCollisionWorld() { return collisionWorld; }
    public ToothHealth getToothHealth() { return health; }
    @Override public RunSurvivalService getSurvivalService() { return survivalService; }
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
    @Override public void mainAvatarDead() { loadMainAvatar(); }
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
        RuntimePlayerMotor motor = player.getComponent(RuntimePlayerMotor.class);
        if (motor != null) motor.enterRoom(destination.room);
        return true;
    }

    public void saveRoomState() {
        portalService.finishForSave();
        runtimePhysicsSystem.getPortals().finishForSave();
        RoomState state = new RoomState();
        dropService.save(state);
        placement.setState(state);
    }

    public RoomLink findNavigationTransition() {
        return navigation == null || runtimePlayer == null || health.isDefeated()
                ? null : navigation.findTransition(runtimePlayer.getCollision().bounds,
                        previousPlayerCenterX, lastIntendedX);
    }
}
