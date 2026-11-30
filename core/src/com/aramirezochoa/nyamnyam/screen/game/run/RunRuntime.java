package com.aramirezochoa.nyamnyam.screen.game.run;

import com.aramirezochoa.nyamnyam.Constant;
import com.aramirezochoa.nyamnyam.media.MediaManager;
import com.aramirezochoa.nyamnyam.screen.game.core.GameplayCamera;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.avatar.main.MainAvatar;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomInstance;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomRenderer;
import com.aramirezochoa.nyamnyam.screen.game.status.GameStatus;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;

/** Coordinates input and presentation for the visible room; gameplay belongs to its area. */
public class RunRuntime {
    private final RunState runState;
    private final AreaRuntime area;
    private final GameplayCamera camera = new GameplayCamera();
    private final RoomRenderer roomRenderer;
    private final SpriteBatch entityBatch = new SpriteBatch();
    private final NavigationDebugRenderer navigationDebugRenderer = new NavigationDebugRenderer();
    private boolean perceptionDebug;

    public RunRuntime(MediaManager mediaManager, RunState runState, GameStatus gameStatus) {
        this(mediaManager, runState, gameStatus,
                Constant.MAIN_AVATAR_SPAWN_POSITION.x, Constant.MAIN_AVATAR_SPAWN_POSITION.y, null);
    }

    public RunRuntime(MediaManager mediaManager, RunState runState, GameStatus gameStatus,
                      float spawnX, float spawnY, String entrySlot) {
        this.runState = runState;
        roomRenderer = new RoomRenderer(mediaManager.get("data/stages/tiles.png"));
        area = new AreaRuntime(mediaManager, gameStatus, runState.getToothHealth(),
                runState.getCurrentFloor().getCurrentPlacement(), camera.getViewport(), spawnX, spawnY, entrySlot);
    }

    public void update(float deltaTime) {
        if (Gdx.input.isKeyJustPressed(Input.Keys.F10)) perceptionDebug = !perceptionDebug;
        MainAvatar player = getMainAvatar();
        if (player != null && !runState.getToothHealth().isDefeated()) {
            if (Gdx.input.isKeyPressed(Input.Keys.A)) player.left();
            if (Gdx.input.isKeyPressed(Input.Keys.D)) player.right();
            if (Gdx.input.isKeyPressed(Input.Keys.W)) player.jump();
            if (Gdx.input.isKeyPressed(Input.Keys.SPACE)) player.fire();
        }
        area.update(deltaTime);
    }

    public void render(float deltaTime) {
        RoomInstance room = area.getCurrentRoom();
        if (room == null) {
            return;
        }
        float tileSize = room.getTileSize();
        float worldWidth = (room.getWidth() + 2) * tileSize;
        float worldHeight = (room.getHeight() + 2) * tileSize;
        MainAvatar player = area.getMainAvatar();
        float targetX = player == null ? worldWidth / 2 : player.position.x + player.dimension.x / 2;
        float targetY = player == null ? worldHeight / 2 : player.position.y + player.dimension.y / 2;
        // Physical velocity excludes the position correction caused by collision resolution.
        float movementSpeed = player == null ? Constant.AVATAR_WALK_VELOCITY
                : Math.max(Constant.AVATAR_WALK_VELOCITY, player.velocity.len());
        if (area.getPortalService().consumePlayerTeleport()) camera.follow(targetX, targetY, worldWidth, worldHeight);
        else camera.follow(targetX, targetY, worldWidth, worldHeight, movementSpeed, deltaTime);
        camera.apply();
        OrthographicCamera orthoCamera = camera.getCamera();
        roomRenderer.render(room, orthoCamera.combined);
        if (area.hasNavigation()) {
            navigationDebugRenderer.render(runState.getCurrentFloor().getCurrentPlacement(), orthoCamera.combined);
        }
        navigationDebugRenderer.renderPortals(room, orthoCamera.combined);
        entityBatch.setProjectionMatrix(orthoCamera.combined);
        area.renderEntities(entityBatch, orthoCamera.combined);
        if (perceptionDebug) navigationDebugRenderer.renderPerception(area.getEntityWorld(), orthoCamera.combined);
    }

    public void resize(int width, int height) { camera.resize(width, height); }

    public MainAvatar getMainAvatar() { return area.getMainAvatar(); }
    public RunDropService getDropService() { return area.getDropService(); }
    public RunCombatService getCombatService() { return area.getCombatService(); }
    public void saveRoomState() { area.saveRoomState(); }
    public RoomLink findNavigationTransition() { return area.findNavigationTransition(); }

    public void dispose() {
        area.dispose();
        roomRenderer.dispose();
        navigationDebugRenderer.dispose();
        entityBatch.dispose();
    }
}
