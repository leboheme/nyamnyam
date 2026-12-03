package com.aramirezochoa.nyamnyam.screen.game.run;

import com.aramirezochoa.nyamnyam.Constant;
import com.aramirezochoa.nyamnyam.media.MediaManager;
import com.aramirezochoa.nyamnyam.screen.game.core.GameplayCamera;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.avatar.main.MainAvatar;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.PlayerInput;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeActor;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomInstance;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.utils.Array;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomRenderer;
import com.aramirezochoa.nyamnyam.screen.game.status.GameStatus;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;

/** Coordinates input and presentation for the visible room; gameplay belongs to its area. */
public class RunRuntime {
    private final RunState runState;
    private final Array<AreaRuntime> areas = new Array<AreaRuntime>();
    private final PlacedRoom placement;
    private final Matrix4 areaProjection = new Matrix4();
    private final GameplayCamera camera = new GameplayCamera();
    private final RoomRenderer roomRenderer;
    private final SpriteBatch entityBatch = new SpriteBatch();
    private final NavigationDebugRenderer navigationDebugRenderer = new NavigationDebugRenderer();
    private final PlayerInput playerInput = new PlayerInput();
    private final PlayerInput touchInput = new PlayerInput();
    private boolean perceptionDebug;

    public RunRuntime(MediaManager mediaManager, RunState runState, GameStatus gameStatus) {
        this(mediaManager, runState, gameStatus,
                Constant.MAIN_AVATAR_SPAWN_POSITION.x, Constant.MAIN_AVATAR_SPAWN_POSITION.y);
    }

    public RunRuntime(MediaManager mediaManager, RunState runState, GameStatus gameStatus,
                      float spawnX, float spawnY) {
        this(mediaManager, runState, gameStatus, spawnX, spawnY, 0);
    }

    public RunRuntime(MediaManager mediaManager, RunState runState, GameStatus gameStatus,
                      float spawnX, float spawnY, int entryArea) {
        this.runState = runState;
        placement = runState.getCurrentFloor().getCurrentPlacement();
        roomRenderer = new RoomRenderer(mediaManager.get("data/stages/tiles.png"));
        for (int i = 0; i < placement.getAreas().size; i++) {
            PlacedArea placedArea = placement.getAreas().get(i);
            AreaRuntime runtime = new AreaRuntime(mediaManager, gameStatus, runState.getToothHealth(),
                    placedArea, camera.getViewport(), spawnX, spawnY, i == entryArea,
                    playerInput);
            runtime.getPortalService().setRenderOffset(0, placedArea.getOffsetY());
            runtime.getRuntimePhysicsSystem().getPortals()
                    .setRenderContext(camera.getViewport(), placedArea.getOffsetY());
            areas.add(runtime);
        }
        if (placement.hasInternalPortalConnection()) {
            areas.get(0).getPortalService().connectPlayerDestination(areas.get(1).getPortalService());
            areas.get(1).getPortalService().connectPlayerDestination(areas.get(0).getPortalService());
            areas.get(0).getRuntimePhysicsSystem().getPortals()
                    .connectPlayerDestination(areas.get(1).getRuntimePhysicsSystem().getPortals());
            areas.get(1).getRuntimePhysicsSystem().getPortals()
                    .connectPlayerDestination(areas.get(0).getRuntimePhysicsSystem().getPortals());
        }
    }

    public void update(float deltaTime) {
        if (Gdx.input.isKeyJustPressed(Input.Keys.F10)) perceptionDebug = !perceptionDebug;
        PlayerInput input = playerInput;
        input.left = touchInput.left || Gdx.input.isKeyPressed(Input.Keys.A)
                || Gdx.input.isKeyPressed(Input.Keys.LEFT);
        input.right = touchInput.right || Gdx.input.isKeyPressed(Input.Keys.D)
                || Gdx.input.isKeyPressed(Input.Keys.RIGHT);
        input.jump = touchInput.jump || Gdx.input.isKeyPressed(Input.Keys.K);
        input.action = touchInput.action || Gdx.input.isKeyPressed(Input.Keys.J);
        AreaRuntime source = playerArea();
        for (AreaRuntime runtime : areas) runtime.update(deltaTime);
        if (areas.size == 2) {
            AreaRuntime destination = areas.get(0) == source ? areas.get(1) : areas.get(0);
            source.transferRuntimePlayerTo(destination);
        }
        touchInput.clear();
    }

    public void touchLeft() { touchInput.left = true; }
    public void touchRight() { touchInput.right = true; }
    public void touchJump() { touchInput.jump = true; }
    public void touchAction() { touchInput.action = true; }

    public void render(float deltaTime) {
        RoomInstance room = placement.getRoom();
        float worldWidth = (room.getWidth() + 2) * room.getTileSize();
        float worldHeight = 0;
        for (PlacedArea placedArea : placement.getAreas()) {
            worldHeight = Math.max(worldHeight, placedArea.getOffsetY()
                    + (placedArea.getRoom().getHeight() + 2) * room.getTileSize());
        }
        RuntimeActor player = playerArea().getRuntimePlayer();
        float targetX = player == null ? worldWidth / 2
                : player.getTransform().position.x + player.getTransform().size.x / 2;
        float targetY = player == null ? worldHeight / 2
                : player.getTransform().position.y + player.getTransform().size.y / 2;
        if (player != null) targetY += placement.getAreas().get(areas.indexOf(playerArea(), true)).getOffsetY();
        float speed = player == null ? Constant.AVATAR_WALK_VELOCITY
                : Math.max(Constant.AVATAR_WALK_VELOCITY, player.getMotion().velocity.len());
        boolean teleported = false;
        for (AreaRuntime runtime : areas) teleported |= runtime.getPortalService().consumePlayerTeleport();
        for (AreaRuntime runtime : areas) teleported |= runtime.getRuntimePhysicsSystem()
                .getPortals().consumePlayerTeleport();
        if (teleported) camera.follow(targetX, targetY, worldWidth, worldHeight);
        else camera.follow(targetX, targetY, worldWidth, worldHeight, speed, deltaTime);
        camera.apply();
        for (int i = 0; i < areas.size; i++) {
            AreaRuntime runtime = areas.get(i);
            PlacedArea placedArea = placement.getAreas().get(i);
            areaProjection.set(camera.getCamera().combined).translate(0, placedArea.getOffsetY(), 0);
            roomRenderer.render(placedArea.getRoom(), areaProjection);
            if (placedArea.getRoom().getWidth() == 18
                    && (placedArea.getRoom().getHeight() == 11 || placedArea.getRoom().getHeight() == 23)) {
                roomRenderer.renderBoundary(placedArea.getRoom(), areaProjection);
            }
            if (runtime.hasNavigation()) navigationDebugRenderer.render(placedArea, areaProjection);
            navigationDebugRenderer.renderPortals(placedArea.getRoom(), areaProjection);
            entityBatch.setProjectionMatrix(areaProjection);
            runtime.renderEntities(entityBatch, areaProjection);
            if (perceptionDebug) {
                navigationDebugRenderer.renderPerception(runtime.getEntityWorld(), areaProjection);
                navigationDebugRenderer.renderRuntimePerception(runtime.getRuntimeWorld(), areaProjection);
                navigationDebugRenderer.renderLedges(placedArea.getRoom(), areaProjection);
            }
        }
    }

    public void resize(int width, int height) { camera.resize(width, height); }

    private AreaRuntime playerArea() {
        for (AreaRuntime runtime : areas) if (runtime.getRuntimePlayer() != null) return runtime;
        return areas.first();
    }

    public String getCurrentLayoutName() { return playerArea().getCurrentRoom().getLayout().getName(); }

    public int getCurrentAreaIndex() { return areas.indexOf(playerArea(), true); }

    public MainAvatar getMainAvatar() { return playerArea().getMainAvatar(); }
    public RunDropService getDropService() { return playerArea().getDropService(); }
    public RunCombatService getCombatService() { return playerArea().getCombatService(); }
    public void saveRoomState() { for (AreaRuntime runtime : areas) runtime.saveRoomState(); }
    public RoomLink findNavigationTransition() { return playerArea().findNavigationTransition(); }

    public void dispose() {
        for (AreaRuntime runtime : areas) runtime.dispose();
        roomRenderer.dispose();
        navigationDebugRenderer.dispose();
        entityBatch.dispose();
    }
}
