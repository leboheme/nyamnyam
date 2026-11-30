package com.aramirezochoa.nyamnyam.screen.game.run;

import com.aramirezochoa.nyamnyam.Constant;
import com.aramirezochoa.nyamnyam.media.MediaManager;
import com.aramirezochoa.nyamnyam.screen.game.core.GameplayCamera;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.avatar.main.MainAvatar;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomInstance;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomLoader;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomAppearance;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomMaterial;
import com.badlogic.gdx.math.Matrix4;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomRenderer;
import com.aramirezochoa.nyamnyam.screen.game.status.GameStatus;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;

/** Coordinates input and presentation for the visible room; gameplay belongs to its area. */
public class RunRuntime {
    private final RunState runState;
    private AreaRuntime area;
    private AreaRuntime upperArea;
    private PlacedRoom previewLower;
    private PlacedRoom previewUpper;
    private final MediaManager mediaManager;
    private final GameStatus gameStatus;
    private final Matrix4 upperProjection = new Matrix4();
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
        this.mediaManager = mediaManager;
        this.gameStatus = gameStatus;
        roomRenderer = new RoomRenderer(mediaManager.get("data/stages/tiles.png"));
        area = new AreaRuntime(mediaManager, gameStatus, runState.getToothHealth(),
                runState.getCurrentFloor().getCurrentPlacement(), camera.getViewport(), spawnX, spawnY, entrySlot, true);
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
        if (upperArea != null) {
            upperArea.update(deltaTime);
            if (area.getMainAvatar() != null) area.transferPlayerTo(upperArea);
            else upperArea.transferPlayerTo(area);
        }
    }

    public void render(float deltaTime) {
        RoomInstance room = area.getCurrentRoom();
        if (room == null) {
            return;
        }
        float tileSize = room.getTileSize();
        float worldWidth = (room.getWidth() + 2) * tileSize;
        float worldHeight = upperArea == null ? (room.getHeight() + 2) * tileSize : 25 * tileSize;
        MainAvatar player = getMainAvatar();
        float targetX = player == null ? worldWidth / 2 : player.position.x + player.dimension.x / 2;
        float targetY = player == null ? worldHeight / 2 : player.position.y + player.dimension.y / 2;
        if (upperArea != null && upperArea.getMainAvatar() != null) targetY += 12 * tileSize;
        // Physical velocity excludes the position correction caused by collision resolution.
        float movementSpeed = player == null ? Constant.AVATAR_WALK_VELOCITY
                : Math.max(Constant.AVATAR_WALK_VELOCITY, player.velocity.len());
        boolean teleported = area.getPortalService().consumePlayerTeleport();
        if (upperArea != null) teleported |= upperArea.getPortalService().consumePlayerTeleport();
        if (teleported) camera.follow(targetX, targetY, worldWidth, worldHeight);
        else camera.follow(targetX, targetY, worldWidth, worldHeight, movementSpeed, deltaTime);
        camera.apply();
        OrthographicCamera orthoCamera = camera.getCamera();
        roomRenderer.render(room, orthoCamera.combined);
        if (upperArea != null) roomRenderer.renderBoundary(room, orthoCamera.combined);
        if (area.hasNavigation()) {
            navigationDebugRenderer.render(runState.getCurrentFloor().getCurrentPlacement(), orthoCamera.combined);
        }
        navigationDebugRenderer.renderPortals(room, orthoCamera.combined);
        entityBatch.setProjectionMatrix(orthoCamera.combined);
        area.renderEntities(entityBatch, orthoCamera.combined);
        if (perceptionDebug) navigationDebugRenderer.renderPerception(area.getEntityWorld(), orthoCamera.combined);
        if (upperArea != null) {
            // Local upper coordinates start at the shared separator (row 12).
            upperProjection.set(orthoCamera.combined).translate(0, 12 * tileSize, 0);
            roomRenderer.render(upperArea.getCurrentRoom(), upperProjection);
            roomRenderer.renderBoundary(upperArea.getCurrentRoom(), upperProjection);
            navigationDebugRenderer.renderPortals(upperArea.getCurrentRoom(), upperProjection);
            entityBatch.setProjectionMatrix(upperProjection);
            upperArea.renderEntities(entityBatch, upperProjection);
            if (perceptionDebug) navigationDebugRenderer.renderPerception(upperArea.getEntityWorld(), upperProjection);
        }
    }

    /** Fixed experiment, deliberately separate from the generated map and its persistence. */
    public void previewSplitRoom() {
        if (upperArea == null) {
            RoomLoader loader = new RoomLoader();
            RoomInstance lower = loader.load("data/rooms/experiments/lower.json");
            RoomInstance upper = loader.load("data/rooms/experiments/upper.json");
            lower.setAppearance(RoomMaterial.FLOOR, RoomAppearance.STATIC_TILES);
            upper.setAppearance(RoomMaterial.FLOOR, RoomAppearance.STATIC_TILES);
            previewLower = new PlacedRoom(null, lower, 0, 0);
            previewUpper = new PlacedRoom(null, upper, 0, 0);
        } else {
            // Debug re-entry boundary: snapshots survive, incomplete encounters are reconstructed.
            area.saveRoomState();
            upperArea.saveRoomState();
        }
        RoomInstance lower = previewLower.getRoom();
        RoomInstance upper = previewUpper.getRoom();
        area.dispose();
        if (upperArea != null) upperArea.dispose();
        area = new AreaRuntime(mediaManager, gameStatus, runState.getToothHealth(),
                previewLower, camera.getViewport(), 144, 16, null, true);
        upperArea = new AreaRuntime(mediaManager, gameStatus, runState.getToothHealth(),
                previewUpper, camera.getViewport(), 0, 0, null, false);
        upperArea.getPortalService().setRenderOffset(0, 12 * lower.getTileSize());
        if (lower.getPortals().size == 1 && upper.getPortals().size == 1) {
            area.getPortalService().connectPlayerDestination(upperArea.getPortalService());
            upperArea.getPortalService().connectPlayerDestination(area.getPortalService());
        }
    }

    public void resize(int width, int height) { camera.resize(width, height); }

    private AreaRuntime playerArea() {
        return area.getMainAvatar() != null || upperArea == null ? area : upperArea;
    }

    public MainAvatar getMainAvatar() { return playerArea().getMainAvatar(); }
    public RunDropService getDropService() { return playerArea().getDropService(); }
    public RunCombatService getCombatService() { return playerArea().getCombatService(); }
    public void saveRoomState() { if (upperArea == null) area.saveRoomState(); }
    public RoomLink findNavigationTransition() { return upperArea == null ? area.findNavigationTransition() : null; }

    public void dispose() {
        area.dispose();
        if (upperArea != null) upperArea.dispose();
        roomRenderer.dispose();
        navigationDebugRenderer.dispose();
        entityBatch.dispose();
    }
}
