package com.aramirezochoa.nyamnyam.screen.game;

import com.aramirezochoa.nyamnyam.Constant;
import com.aramirezochoa.nyamnyam.DataManager;
import com.aramirezochoa.nyamnyam.activity.ActivityManager;
import com.aramirezochoa.nyamnyam.input.InputManager;
import com.aramirezochoa.nyamnyam.i18n.LanguageManager;
import com.aramirezochoa.nyamnyam.media.MediaManager;
import com.aramirezochoa.nyamnyam.screen.AbstractScreen;
import com.aramirezochoa.nyamnyam.screen.ScreenManager;
import com.aramirezochoa.nyamnyam.screen.ScreenType;
import com.aramirezochoa.nyamnyam.screen.game.debug.DebugConsole;
import com.aramirezochoa.nyamnyam.screen.game.debug.RoomCommand;
import com.aramirezochoa.nyamnyam.screen.game.gui.RoomMapRenderer;
import com.aramirezochoa.nyamnyam.screen.game.debug.SeedCommand;
import com.aramirezochoa.nyamnyam.screen.game.debug.KillAllCommand;
import com.aramirezochoa.nyamnyam.screen.game.debug.DestroyBlocksCommand;
import com.aramirezochoa.nyamnyam.screen.game.debug.SpawnCommand;
import com.aramirezochoa.nyamnyam.screen.game.debug.RestartCommand;
import com.aramirezochoa.nyamnyam.screen.game.debug.StatsCommand;
import com.aramirezochoa.nyamnyam.screen.game.debug.SodaCommand;
import com.aramirezochoa.nyamnyam.screen.game.gui.GameUserInterface;
import com.aramirezochoa.nyamnyam.screen.game.input.GamePad;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomLoader;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomConnector;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomInstance;
import com.aramirezochoa.nyamnyam.screen.game.run.FloorState;
import com.aramirezochoa.nyamnyam.screen.game.run.PlacedRoom;
import com.aramirezochoa.nyamnyam.screen.game.run.RoomEntryResolver;
import com.aramirezochoa.nyamnyam.screen.game.run.RoomLink;
import com.aramirezochoa.nyamnyam.screen.game.run.RunRuntime;
import com.aramirezochoa.nyamnyam.screen.game.run.RunFactory;
import com.aramirezochoa.nyamnyam.screen.game.run.RunState;
import com.aramirezochoa.nyamnyam.screen.game.status.GameStatus;
import com.aramirezochoa.nyamnyam.screen.menu.MenuAction;
import com.aramirezochoa.nyamnyam.store.StoreManager;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.InputMultiplexer;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.utils.viewport.ExtendViewport;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.NYAM_LOGICAL_WIDTH;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.NYAM_LOGICAL_HEIGHT;

/**
 * Created by boheme on 13/01/15.
 */
public class GameScreen extends AbstractScreen {

    // Temporarily disabled while reviewing the room framing on desktop.
    private static final boolean TOUCH_CONTROLS_ENABLED = false;

    private GameUserInterface gameUserInterface;
    private GamePad gamePad;
    private DebugConsole debugConsole;
    private RoomMapRenderer roomMapRenderer;
    private ExtendViewport hudViewport;
    private RunState runState;
    private GameStatus gameStatus;
    private final RunFactory runFactory = new RunFactory(new RoomLoader());
    private RunRuntime runRuntime;
    private String debugRoomPath;
    private String debugRoomLayout;

    public GameScreen() {
        super(MediaManager.GAME);
    }

    @Override
    public void show() {
        gameStatus = DataManager.INSTANCE.getGameStatus();

        hudViewport = new ExtendViewport(Constant.SCREEN_WIDTH, Constant.SCREEN_HEIGHT);
        hudViewport.update(Gdx.graphics.getWidth(), Gdx.graphics.getHeight(), true);
        gameUserInterface = new GameUserInterface(getMediaManager(), hudViewport);
        gameStatus.addListener(gameUserInterface);

        gamePad = new GamePad(getMediaManager(), new GamePad.PlayerActions() {
            @Override public void left() {
                if (runRuntime != null) runRuntime.touchLeft();
            }
            @Override public void right() {
                if (runRuntime != null) runRuntime.touchRight();
            }
            @Override public void action() {
                if (runRuntime != null) runRuntime.touchAction();
            }
            @Override public void jump() {
                if (runRuntime != null) runRuntime.touchJump();
            }
        }, hudViewport);
        gamePad.layoutControls();
        debugConsole = new DebugConsole(getMediaManager(), hudViewport);
        roomMapRenderer = new RoomMapRenderer(hudViewport);
        debugConsole.registerCommand(new SeedCommand(this::startGeneratedRun, this::roomStatus));
        debugConsole.registerCommand(new RoomCommand(this::startDebugRoom));
        debugConsole.registerCommand(new RestartCommand(this::restartRun));
        debugConsole.registerCommand(new SpawnCommand(id -> runRuntime == null ? -1 : runRuntime.spawnPickup(id)));
        debugConsole.registerCommand(new DestroyBlocksCommand(() -> runRuntime == null ? -1 : runRuntime.destroyBlocks()));
        debugConsole.registerCommand(new KillAllCommand(() -> runRuntime == null ? -1 : runRuntime.killAll()));
        debugConsole.registerCommand(new StatsCommand(() -> runState));
        debugConsole.registerCommand(new SodaCommand(() -> runState));

        InputMultiplexer im = new InputMultiplexer();
        im.addProcessor(debugConsole);
        if (TOUCH_CONTROLS_ENABLED) im.addProcessor(gamePad);
        im.addProcessor(gameUserInterface.getStage());
        Gdx.input.setInputProcessor(im);

        StoreManager.INSTANCE.checkExtraItems();

        startGeneratedRun(MathUtils.random.nextLong());
    }

    private void restartRun() {
        if (debugRoomPath == null) startGeneratedRun(runState.getCurrentFloor().getSeed());
        else startDebugRoom(debugRoomPath, debugRoomLayout);
    }

    private void startGeneratedRun(long seed) {
        startRun(runFactory.createGeneratedFloor(seed), false);
        debugRoomPath = null;
        debugRoomLayout = null;
    }

    private String startDebugRoom(String query, String layoutName) {
        FloorState floor = runFactory.createDebugFloor(query, layoutName);
        startRun(floor, true);
        debugRoomPath = floor.getCurrentPlacement().getTemplatePath();
        debugRoomLayout = floor.getCurrentPlacement().getRoom().getLayout().getName();
        return debugRoomPath + " (layout " + (debugRoomLayout == null ? "-" : debugRoomLayout) + ")";
    }

    private void startRun(FloorState floor, boolean debugRoom) {
        PlacedRoom placement = floor.getCurrentPlacement();
        Vector2 spawn = null;
        if (debugRoom) {
            for (RoomConnector connector : placement.getRoom().getConnectors()) {
                try {
                    spawn = RoomEntryResolver.atConnector(placement, connector, NYAM_LOGICAL_WIDTH, NYAM_LOGICAL_HEIGHT);
                    break;
                } catch (IllegalStateException ignored) {
                    // A room under construction may not have a usable arrival at every door yet.
                }
            }
        }
        if (spawn == null) spawn = RoomEntryResolver.initial(placement, NYAM_LOGICAL_WIDTH, NYAM_LOGICAL_HEIGHT);
        disposeRunRuntime();
        runState = new RunState();
        runState.addFloor(floor);
        gameUserInterface.setRunState(runState);
        runRuntime = new RunRuntime(getMediaManager(), runState, gameStatus, spawn.x, spawn.y);
        gameStatus.setGameState(GameState.IN_GAME);
    }

    private String roomStatus() {
        if (debugRoomPath != null) {
            return LanguageManager.INSTANCE.getString("debugRoomLoaded", debugRoomPath + " (layout "
                    + (debugRoomLayout == null ? "-" : debugRoomLayout) + ")");
        }
        FloorState floor = runState.getCurrentFloor();
        return "Area " + floor.getAreaName() + ", seed " + floor.getSeed() + ", room "
                + (floor.getCurrentRoomIndex() + 1) + "/" + floor.getRooms().size
                + " (" + floor.getCurrentPlacement().getTemplatePath()
                + ", layout " + runRuntime.getCurrentLayoutName() + ")";
    }

    private void changeRoomIfRequested() {
        RoomLink link = runRuntime.findNavigationTransition();
        if (link == null) return;
        FloorState floor = runState.getCurrentFloor();
        PlacedRoom destination = floor.getRooms().get(link.getRoomIndex());
        RoomInstance room = destination.getRoom();
        RoomConnector entrance = null;
        for (RoomConnector connector : room.getConnectors()) {
            if (connector.getSlot().equals(link.getSlot())) {
                entrance = connector;
                break;
            }
        }
        if (entrance == null) throw new IllegalStateException("Missing linked connector " + link.getSlot());
        Vector2 spawn = RoomEntryResolver.atConnector(destination, entrance,
                NYAM_LOGICAL_WIDTH, NYAM_LOGICAL_HEIGHT);
        runRuntime.saveRoomState();
        disposeRunRuntime();
        floor.setCurrentRoomIndex(link.getRoomIndex());
        runRuntime = new RunRuntime(getMediaManager(), runState, gameStatus,
                spawn.x, spawn.y);
    }

    @Override
    public void render(float delta) {
        // check if deltaTime isn't very high to avoid passing walls and so
        if (delta > Constant.GAME_MAX_LAG) {
            delta = Constant.GAME_MAX_LAG;
        }

        if (!gameStatus.isPaused()) {
            if (TOUCH_CONTROLS_ENABLED) gamePad.update(delta);
            runRuntime.update(delta, !debugConsole.isOpen());
            changeRoomIfRequested();
        }
        gameUserInterface.update(delta);

        // Render
        Gdx.graphics.getGL20().glClearColor(0f, 0f, 0f, 1f);
        Gdx.graphics.getGL20().glClear(GL20.GL_COLOR_BUFFER_BIT | GL20.GL_DEPTH_BUFFER_BIT);

        runRuntime.render(delta);
        gameUserInterface.render(delta);
        if (TOUCH_CONTROLS_ENABLED && !gameStatus.isPaused()) {
            gamePad.render(delta);
        }
        roomMapRenderer.render(runState.getCurrentFloor(),
                !debugConsole.isOpen() && Gdx.input.isKeyPressed(Input.Keys.TAB));
        debugConsole.render();

        if (!debugConsole.consumeMenuInput()) {
            MenuAction menuAction = InputManager.INSTANCE.getMenuAction();
            switch (menuAction) {
                case PAUSE:
                    gameStatus.setGameState(GameState.PAUSE);
                    break;
                case CONTINUE:
                    gameStatus.setGameState(GameState.IN_GAME);
                    break;
                case EXIT:
                    gameUserInterface.showConfirmExit();
                    break;
                case CONFIRM:
                    getMediaManager().stopAllThemes();
                    ActivityManager.INSTANCE.showBannerAd(false);
                    ScreenManager.INSTANCE.changeTo(ScreenType.MENU);
                    break;
                default:
                    if (isBackJustPressed()) {
                        if (GameState.PAUSE.equals(gameStatus.getGameState())) {
                            gameStatus.setGameState(GameState.IN_GAME);
                        } else if (GameState.IN_GAME.equals(gameStatus.getGameState())) {
                            gameStatus.setGameState(GameState.PAUSE);
                        }
                    }
            }
        }
    }

    @Override
    public void pause() {
        if (GameState.IN_GAME.equals(gameStatus.getGameState())) {
            gameStatus.setGameState(GameState.PAUSE);
        }
    }

    @Override
    public void resize(int width, int height) {
        if (runRuntime != null) runRuntime.resize(width, height);
        if (hudViewport != null) hudViewport.update(width, height, true);
        if (gameUserInterface != null) gameUserInterface.resize();
        if (gamePad != null) gamePad.layoutControls();
    }

    private void disposeRunRuntime() {
        RunRuntime previous = runRuntime;
        runRuntime = null;
        if (previous != null) previous.dispose();
    }

    @Override
    public void dispose() {
        disposeRunRuntime();
        gameStatus.removeListener(gameUserInterface);
        gameUserInterface.dispose();
        gamePad.dispose();
        debugConsole.dispose();
        roomMapRenderer.dispose();
        super.dispose();
    }

    public interface GameScreenComponent {
        void update(float deltaTime);

        void render(float deltaTime);

        void dispose();
    }

}
