package com.aramirezochoa.nyamnyam.screen.game.run;

import com.aramirezochoa.nyamnyam.Constant;
import com.aramirezochoa.nyamnyam.DataManager;
import com.aramirezochoa.nyamnyam.media.MediaManager;
import com.aramirezochoa.nyamnyam.screen.game.core.CollisionWorld;
import com.aramirezochoa.nyamnyam.screen.game.core.EntityWorld;
import com.aramirezochoa.nyamnyam.screen.game.core.GameplayCamera;
import com.aramirezochoa.nyamnyam.screen.game.core.GameplayContext;
import com.aramirezochoa.nyamnyam.screen.game.core.RoomCollisionWorld;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.EntityFactory;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.avatar.Avatar;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.avatar.enemy.Enemy;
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
import com.aramirezochoa.nyamnyam.screen.game.room.RoomRenderer;
import com.aramirezochoa.nyamnyam.screen.game.status.GameStatus;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.utils.Array;

/** Runtime systems for the active run. */
public class RunRuntime implements GameplayContext {

    private final RunState runState;
    private final GameStatus gameStatus;
    private final MediaManager mediaManager;
    private final TextureAtlas textureAtlas;
    private final EntityWorld entityWorld = new EntityWorld();
    private final RoomCompletionService roomCompletionService;
    private final GameplayCamera camera = new GameplayCamera();
    private final RoomRenderer roomRenderer;
    private final SpriteBatch entityBatch = new SpriteBatch();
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
    private final NavigationDebugRenderer navigationDebugRenderer;
    private final float spawnX;
    private final float spawnY;
    private float lastIntendedX;
    private long nextEntityId;
    private boolean perceptionDebug;

    public RunRuntime(MediaManager mediaManager, RunState runState, GameStatus gameStatus) {
        this(mediaManager, runState, gameStatus,
                Constant.MAIN_AVATAR_SPAWN_POSITION.x, Constant.MAIN_AVATAR_SPAWN_POSITION.y, null);
    }

    public RunRuntime(MediaManager mediaManager, RunState runState, GameStatus gameStatus,
                      float spawnX, float spawnY, String entrySlot) {
        this.runState = runState;
        this.gameStatus = gameStatus;
        this.mediaManager = mediaManager;
        this.spawnX = spawnX;
        this.spawnY = spawnY;
        PlacedRoom placement = runState.getCurrentFloor().getCurrentPlacement();
        navigation = placement.getTemplatePath() == null ? null : new RoomNavigation(placement, entrySlot);
        navigationDebugRenderer = new NavigationDebugRenderer();
        textureAtlas = mediaManager.get("data/game/game.atlas");
        roomRenderer = new RoomRenderer(mediaManager.get("data/stages/tiles.png"));
        collisionWorld = navigation == null ? new RoomCollisionWorld(runState.getCurrentRoom())
                : new NavigationCollisionWorld(placement);
        bubbleTerrain = new BubbleTerrain(collisionWorld);
        portalService = new RoomPortalService(runState.getCurrentRoom(), bubbleTerrain, camera.getViewport());
        physicsSystem = new RunPhysicsSystem(collisionWorld, portalService);
        bubbleContactSystem = new BubbleContactSystem(bubbleTerrain);
        combatService = new RunCombatService(this);
        roomCompletionService = new RoomCompletionService(runState.getCurrentRoom(), entityWorld, combatService);
        dropService = new RunDropService(this);
        survivalService = new RunSurvivalService(this, runState.getToothHealth());
        bubbleAttractionService = new BubbleAttractionService(runState.getCurrentRoom());
        bubbleEmitterService = new RoomBubbleEmitterService(this);
        loadMainAvatar();
        loadEnemies();
        loadMeals(placement.getState() != null);
        if (placement.getState() != null) placement.getState().restore(this);
        roomCompletionService.update();
    }

    public void update(float deltaTime) {
        if (Gdx.input.isKeyJustPressed(Input.Keys.F10)) perceptionDebug = !perceptionDebug;
        if (runState.getToothHealth().isDefeated()) {
            entityWorld.getMainAvatar().update(deltaTime);
            dropService.update(deltaTime);
            combatService.update(deltaTime);
            physicsSystem.update(entityWorld, dropService.getPickups(), deltaTime, false);
            portalService.update(deltaTime);
            survivalService.updateDefeat(deltaTime);
            return;
        }
        MainAvatar player = entityWorld.getMainAvatar();
        if (player != null) {
            if (Gdx.input.isKeyPressed(Input.Keys.A)) player.left();
            if (Gdx.input.isKeyPressed(Input.Keys.D)) player.right();
            if (Gdx.input.isKeyPressed(Input.Keys.W)) player.jump();
            if (Gdx.input.isKeyPressed(Input.Keys.SPACE)) player.fire();
        }
        boolean jumpRequested = player != null && player.consumeJumpRequest();
        float intendedX = player == null ? 0 : player.velocity.x;
        float intendedY = player == null ? 0 : player.velocity.y;
        lastIntendedX = intendedX;
        bubbleEmitterService.update(deltaTime);
        entityWorld.update(deltaTime);
        if (runState.getToothHealth().isDefeated()) return;
        dropService.update(deltaTime);
        combatService.update(deltaTime);
        physicsSystem.update(entityWorld, dropService.getPickups(), deltaTime, true);
        bubbleContactSystem.update(entityWorld, deltaTime, jumpRequested, intendedX, intendedY);
        roomCompletionService.update();
        portalService.update(deltaTime);
    }

    public void render(float deltaTime) {
        RoomInstance room = runState.getCurrentRoom();
        if (room == null) {
            return;
        }
        float tileSize = room.getTileSize();
        float worldWidth = (room.getWidth() + 2) * tileSize;
        float worldHeight = (room.getHeight() + 2) * tileSize;
        MainAvatar player = entityWorld.getMainAvatar();
        float targetX = player == null ? worldWidth / 2 : player.position.x + player.dimension.x / 2;
        float targetY = player == null ? worldHeight / 2 : player.position.y + player.dimension.y / 2;
        // Physical velocity excludes the position correction caused by collision resolution.
        float movementSpeed = player == null ? Constant.AVATAR_WALK_VELOCITY
                : Math.max(Constant.AVATAR_WALK_VELOCITY, player.velocity.len());
        if (portalService.consumePlayerTeleport()) camera.follow(targetX, targetY, worldWidth, worldHeight);
        else camera.follow(targetX, targetY, worldWidth, worldHeight, movementSpeed, deltaTime);
        camera.apply();
        OrthographicCamera orthoCamera = camera.getCamera();
        roomRenderer.render(room, orthoCamera.combined);
        if (navigation != null) {
            navigationDebugRenderer.render(runState.getCurrentFloor().getCurrentPlacement(), orthoCamera.combined);
        }
        navigationDebugRenderer.renderPortals(room, orthoCamera.combined);
        entityBatch.setProjectionMatrix(orthoCamera.combined);
        entityWorld.render(entityBatch);
        combatService.render(entityBatch);
        dropService.render(entityBatch);
        dropService.renderPickups(orthoCamera.combined);
        if (perceptionDebug) navigationDebugRenderer.renderPerception(entityWorld, orthoCamera.combined);
    }

    public void resize(int width, int height) {
        camera.resize(width, height);
    }

    public void dispose() {
        if (entityWorld.getMainAvatar() != null) {
            entityWorld.getMainAvatar().free();
            entityWorld.setMainAvatar(null);
        }
        dropService.dispose();
        combatService.dispose();
        entityWorld.clear();
        roomRenderer.dispose();
        if (navigationDebugRenderer != null) navigationDebugRenderer.dispose();
        entityBatch.dispose();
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
        if (runState.getToothHealth().isDefeated()) survivalService.beginDefeat(avatar);
    }

    private void loadEnemies() {
        RoomInstance room = runState.getCurrentRoom();
        if (room == null || room.getLayout() == null || room.isCombatCleared()) {
            return;
        }
        int tileSize = room.getTileSize();
        for (int i = 0; i < room.getLayout().getEnemies().size; i++) {
            RoomEnemySpawn spawn = room.getLayout().getEnemies().get(i);
            Enemy enemy = EntityFactory.enemy(spawn.getType(),
                    (spawn.getX() + 1) * tileSize, (spawn.getY() + 1) * tileSize,
                    spawn.getFacing(), this);
            addEnemy(enemy);
        }
    }

    private void loadMeals(boolean restoring) {
        RoomInstance room = runState.getCurrentRoom();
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
    public ToothHealth getToothHealth() { return runState.getToothHealth(); }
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

    public RoomInstance getCurrentRoom() { return runState.getCurrentRoom(); }

    public BubbleTerrain getBubbleTerrain() { return bubbleTerrain; }

    public MainAvatar getMainAvatar() {
        return entityWorld.getMainAvatar();
    }

    public void saveRoomState() {
        portalService.finishForSave();
        RoomState state = new RoomState();
        dropService.save(state);
        runState.getCurrentFloor().getCurrentPlacement().setState(state);
    }

    public RoomLink findNavigationTransition() {
        return navigation == null || runState.getToothHealth().isDefeated()
                || portalService.isInTransit(getMainAvatar())
                ? null : navigation.findTransition(getMainAvatar(), lastIntendedX);
    }
}
