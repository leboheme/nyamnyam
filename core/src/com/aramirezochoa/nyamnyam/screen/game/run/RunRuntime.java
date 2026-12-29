package com.aramirezochoa.nyamnyam.screen.game.run;

import com.aramirezochoa.nyamnyam.Constant;
import com.aramirezochoa.nyamnyam.media.MediaManager;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomInstance;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomRenderer;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomTileCatalog;
import com.aramirezochoa.nyamnyam.screen.game.room.terrain.RoomPlatformMap.Profile;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.ShotDirection;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.PlayerInput;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Actor;
import com.aramirezochoa.nyamnyam.screen.game.status.GameStatus;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Vector2;

/** Coordinates input and presentation for the visible room; gameplay belongs to its area. */
public class RunRuntime {
    private final PlacedRoom placement;
    private final RoomRuntime roomRuntime;
    private final GameplayCamera camera;
    private final Vector2 portalDestination = new Vector2();
    private final RoomRenderer roomRenderer;
    private final RoomDoorRenderer doorRenderer;
    private final SpriteBatch entityBatch = new SpriteBatch();
    private final NavigationDebugRenderer navigationDebugRenderer = new NavigationDebugRenderer();
    private final PlayerInput playerInput = new PlayerInput();
    private final PlayerInput touchInput = new PlayerInput();
    private boolean actorDebug;
    private boolean jumpBlockedByInteraction;
    private final Profile[] platformProfiles = Profile.values();
    private int platformProfileIndex = -1;
    private final BitmapFont debugResistanceFont;

    public RunRuntime(MediaManager mediaManager, RunState runState, GameStatus gameStatus,
                      float spawnX, float spawnY) {
        jumpBlockedByInteraction = Gdx.input.isKeyPressed(Input.Keys.W);
        debugResistanceFont = mediaManager.get("data/game/font-14.fnt");
        placement = runState.getCurrentFloor().getCurrentPlacement();
        camera = new GameplayCamera(Constant.GAMEPLAY_VIEWPORT_WIDTH, Constant.GAMEPLAY_VIEWPORT_HEIGHT);
        String areaName = runState.getCurrentFloor().getAreaName();
        EnvironmentTheme environment = mediaManager.getAreaTheme(areaName);
        long visualSeed = runState.getCurrentFloor().getSeed();
        visualSeed = visualSeed * 31 + (placement.getTemplatePath() == null ? 0 : placement.getTemplatePath().hashCode());
        visualSeed = visualSeed * 31 + placement.getModuleX();
        visualSeed = visualSeed * 31 + placement.getModuleY();
        roomRenderer = new RoomRenderer(environment, mediaManager.getBackground(AreaDefinition.backgroundFor(areaName)),
                new RoomTileCatalog(mediaManager.get("data/game/themes/" + placement.getRoom().getTerrainTheme() + "/tiles.atlas"),
                        Gdx.files.internal("data/game/themes/" + placement.getRoom().getTerrainTheme() + "/tiles.json")),
                visualSeed, placement.getLinks().keySet(), placement.getRoom().getVisual(), mediaManager);
        doorRenderer = new RoomDoorRenderer(environment.atlasFor("ENV_DOOR_"), environment.atlasFor("ENV_PORTAL_"),
                placement.getRoom(), visualSeed);
        roomRuntime = new RoomRuntime(mediaManager, environment, gameStatus, runState,
                placement, spawnX, spawnY, playerInput);
    }

    public void update(float deltaTime, boolean keyboardEnabled) {
        if (Gdx.input.isKeyJustPressed(Input.Keys.F10)) actorDebug = !actorDebug;
        if (Gdx.input.isKeyJustPressed(Input.Keys.F11)) {
            platformProfileIndex++;
            if (platformProfileIndex > platformProfiles.length) platformProfileIndex = -1;
        }
        PlayerInput input = playerInput;
        input.left = touchInput.left || keyboardEnabled && Gdx.input.isKeyPressed(Input.Keys.A);
        input.right = touchInput.right || keyboardEnabled && Gdx.input.isKeyPressed(Input.Keys.D);
        input.crouch = keyboardEnabled && Gdx.input.isKeyPressed(Input.Keys.SHIFT_LEFT);
        input.drop = keyboardEnabled && Gdx.input.isKeyJustPressed(Input.Keys.S);
        boolean jumpKey = keyboardEnabled && Gdx.input.isKeyPressed(Input.Keys.W);
        if (!jumpKey) jumpBlockedByInteraction = false;
        if (keyboardEnabled && Gdx.input.isKeyJustPressed(Input.Keys.W))
            jumpBlockedByInteraction = roomRuntime.interact();
        input.jump = touchInput.jump || jumpKey && !jumpBlockedByInteraction;
        input.action = touchInput.action;
        boolean shotLeft = keyboardEnabled && Gdx.input.isKeyPressed(Input.Keys.LEFT);
        boolean shotRight = keyboardEnabled && Gdx.input.isKeyPressed(Input.Keys.RIGHT);
        boolean shotUp = keyboardEnabled && Gdx.input.isKeyPressed(Input.Keys.UP);
        boolean shotDown = keyboardEnabled && Gdx.input.isKeyPressed(Input.Keys.DOWN);
        input.shotAimHeld = shotLeft || shotRight || shotUp || shotDown;
        input.shotDirection = ShotDirection.fromAxes((shotRight ? 1 : 0) - (shotLeft ? 1 : 0),
                (shotUp ? 1 : 0) - (shotDown ? 1 : 0));
        input.placeSoda = keyboardEnabled && Gdx.input.isKeyJustPressed(Input.Keys.E);
        if (!roomRuntime.getPlayer().getCollision().active) input.clear();
        roomRuntime.update(deltaTime);
        touchInput.clear();
    }

    public void touchLeft() { touchInput.left = true; }
    public void touchRight() { touchInput.right = true; }
    public void touchJump() { touchInput.jump = true; }
    public void touchAction() { touchInput.action = true; }

    public void render(float deltaTime) {
        RoomInstance room = placement.getRoom();
        float worldWidth = (room.getWidth() + 2) * room.getTileSize();
        float worldHeight = (room.getHeight() + 2) * room.getTileSize();
        Actor player = roomRuntime.getPlayer();
        float targetX = player.getTransform().position.x + player.getTransform().size.x / 2;
        float targetY = player.getTransform().position.y + player.getTransform().size.y / 2;
        float speed = Math.max(Constant.AVATAR_WALK_VELOCITY, player.getMotion().velocity.len());
        var portals = roomRuntime.getPhysicsSystem().getPortals();
        float transitProgress = portals.readPlayerTransit(portalDestination);
        if (transitProgress >= 0f) {
            camera.followTransit(portalDestination.x, portalDestination.y, worldWidth, worldHeight, transitProgress);
        } else if (portals.consumePlayerTeleport()) {
            camera.followTransit(targetX, targetY, worldWidth, worldHeight, 1f);
        } else {
            camera.follow(targetX, targetY, worldWidth, worldHeight, speed, deltaTime);
        }
        camera.apply();
        Matrix4 projection = camera.getCamera().combined;
        entityBatch.setProjectionMatrix(projection);
        entityBatch.begin();
        roomRenderer.render(room, entityBatch);
        doorRenderer.render(placement, entityBatch);
        entityBatch.end();
        if (actorDebug && roomRuntime.hasNavigation()) navigationDebugRenderer.render(placement, projection);
        navigationDebugRenderer.renderPortals(room, projection);
        roomRuntime.renderEntities(entityBatch);
        entityBatch.begin();
        roomRenderer.renderForeground(room, entityBatch);
        entityBatch.end();
        if (platformProfileIndex >= 0 || actorDebug) renderDebug(room, projection);
    }

    private void renderDebug(RoomInstance room, Matrix4 projection) {
        BitmapFont.BitmapFontData fontData = debugResistanceFont.getData();
        float scaleX = fontData.scaleX, scaleY = fontData.scaleY;
        boolean integerPositions = debugResistanceFont.usesIntegerPositions();
        try {
            fontData.setScale(scaleX / Constant.WORLD_PIXELS_PER_METER, scaleY / Constant.WORLD_PIXELS_PER_METER);
            debugResistanceFont.setUseIntegerPositions(false);
            if (platformProfileIndex == platformProfiles.length) {
                navigationDebugRenderer.renderAirGraph(roomRuntime.getAirNavigation(), projection);
            } else if (platformProfileIndex >= 0) {
                navigationDebugRenderer.renderPlatformSpans(roomRuntime.getPlatformMap(),
                        platformProfiles[platformProfileIndex], projection, entityBatch, debugResistanceFont);
            }
            if (actorDebug) {
                navigationDebugRenderer.renderActors(roomRuntime.getWorld(), projection);
                navigationDebugRenderer.renderLedges(room, projection);
                navigationDebugRenderer.renderResistance(roomRuntime.getWorld(), entityBatch, debugResistanceFont);
            }
        } finally {
            debugResistanceFont.setUseIntegerPositions(integerPositions);
            fontData.setScale(scaleX, scaleY);
        }
    }

    public void resize(int width, int height) { camera.resize(width, height); }

    public String getCurrentLayoutName() { return placement.getRoom().getLayout().getName(); }
    public int spawnPickup(int id) { return roomRuntime.spawnPickup(id); }
    public int destroyBlocks() { return roomRuntime.destroyBlocks(); }
    public int killAll() { return roomRuntime.killAll(); }
    public void saveRoomState() { roomRuntime.saveRoomState(); }
    public RoomLink findNavigationTransition() { return roomRuntime.findNavigationTransition(); }

    public void dispose() {
        roomRuntime.dispose();
        navigationDebugRenderer.dispose();
        entityBatch.dispose();
    }
}
