package com.aramirezochoa.nyamnyam.screen.game.gui;

import com.badlogic.gdx.graphics.Color;
import com.aramirezochoa.nyamnyam.screen.game.run.RunState;
import com.aramirezochoa.nyamnyam.screen.game.run.ToothHealth;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.*;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.viewport.ExtendViewport;
import com.aramirezochoa.nyamnyam.activity.ActivityManager;
import com.aramirezochoa.nyamnyam.i18n.LanguageManager;
import com.aramirezochoa.nyamnyam.media.MediaManager;
import com.aramirezochoa.nyamnyam.screen.game.GameScreen;
import com.aramirezochoa.nyamnyam.screen.game.GameState;
import com.aramirezochoa.nyamnyam.screen.game.status.GameStatusListener;
import com.aramirezochoa.nyamnyam.screen.menu.MenuAction;

import static com.badlogic.gdx.scenes.scene2d.actions.Actions.sequence;

/**
 * Created by boheme on 13/01/15.
 */
public class GameUserInterface implements GameScreen.GameScreenComponent, GameStatusListener {

    private final Stage stage;
    private Table pauseTable, loseTable;
    private Window confirmWindow;

    private BitmapFont messageFont, bigMessageFont;
    private RunState runState;
    private final ToothSprites toothSprites;
    private final TextureRegion sodaIcon;
    public GameUserInterface(MediaManager mediaManager, ExtendViewport viewport) {
        this.stage = new Stage(viewport);
        TextureAtlas atlas = mediaManager.get("data/game/game.atlas");
        toothSprites = new ToothSprites(atlas);
        sodaIcon = atlas.findRegion("SODA_HUD", 0);
        loadFonts(mediaManager);
        loadButtons((TextureAtlas) mediaManager.get("data/game/gui.atlas"));
    }

    public void setRunState(RunState runState) {
        this.runState = runState;
    }

    private void loadFonts(MediaManager mediaManager) {

        messageFont = mediaManager.get("data/game/font-14.fnt");
        messageFont.setColor(Color.valueOf("e66e04"));

        bigMessageFont = mediaManager.get("data/game/font-52.fnt");
        bigMessageFont.setColor(Color.valueOf("d5de25"));
    }

    private void loadButtons(TextureAtlas textureAtlas) {
        Label.LabelStyle labelStyle = new Label.LabelStyle();
        labelStyle.font = bigMessageFont;
        labelStyle.fontColor = Color.valueOf("f2ff24");
        Label label;

        // PAUSE
        pauseTable = new Table();
        pauseTable.setFillParent(true);
        pauseTable.center();
        pauseTable.setBackground(new TextureRegionDrawable(textureAtlas.findRegion("TABLE_BG")));

        label = new Label(LanguageManager.INSTANCE.getString("pause"), labelStyle);
        pauseTable.add(label).colspan(3).padBottom(20f).row();

        Button.ButtonStyle buttonStyle = MediaManager.createButtonStyle("BUTTON_EXIT", textureAtlas);
        Button button = MediaManager.createButton(buttonStyle, MenuAction.EXIT);
        pauseTable.add(button);

        CheckBox.CheckBoxStyle checkBoxStyle = MediaManager.createCheckBoxStyle("BUTTON_SOUND", textureAtlas, messageFont);
        CheckBox checkBox = MediaManager.createCheckBox(checkBoxStyle);
        pauseTable.add(checkBox).padLeft(50f);

        buttonStyle = MediaManager.createButtonStyle("BUTTON_PLAY", textureAtlas);
        button = MediaManager.createButton(buttonStyle, MenuAction.CONTINUE);
        pauseTable.add(button).padLeft(50f);

        pauseTable.setVisible(false);
        stage.addActor(pauseTable);

        // LOSE TABLE
        loseTable = new Table();
        loseTable.setFillParent(true);
        loseTable.center();
        loseTable.setBackground(new TextureRegionDrawable(textureAtlas.findRegion("TABLE_BG")));

        label = new Label(LanguageManager.INSTANCE.getString("gameOver"), labelStyle);
        loseTable.add(label).colspan(2).padBottom(15f).row();

        buttonStyle = MediaManager.createButtonStyle("BUTTON_EXIT", textureAtlas);
        button = MediaManager.createButton(buttonStyle, MenuAction.EXIT);
        loseTable.add(button).colspan(2).center().row();

        loseTable.setVisible(false);
        stage.addActor(loseTable);

        // confirm dialog in case of exit
        Window.WindowStyle windowStyle = new Window.WindowStyle();
        windowStyle.background = new TextureRegionDrawable(textureAtlas.findRegion("CONFIRM"));
        windowStyle.stageBackground = new TextureRegionDrawable(textureAtlas.findRegion("CONFIRM_BG"));
        windowStyle.titleFont = messageFont;
        confirmWindow = new Window("", windowStyle);
        confirmWindow.setPosition(250, 154);
        confirmWindow.pack();
        confirmWindow.setModal(true);
        confirmWindow.setVisible(false);
        buttonStyle = MediaManager.createButtonStyle("BUTTON_CONFIRM", textureAtlas);
        button = MediaManager.createButton(buttonStyle, MenuAction.CONFIRM);
        confirmWindow.add(button).padBottom(10f);
        buttonStyle = MediaManager.createButtonStyle("BUTTON_CANCEL", textureAtlas);
        button = MediaManager.createButton(buttonStyle, MenuAction.CANCEL);
        button.addListener(new ChangeListener() {
            public void changed(ChangeEvent event, Actor actor) {
                hideConfirmExit();
            }
        });
        confirmWindow.add(button).padBottom(10f).padLeft(50f);
        stage.addActor(confirmWindow);
    }

    @Override
    public void update(float deltaTime) {
        stage.act(deltaTime);
    }

    public void hideConfirmExit() {
        hide(confirmWindow);
    }

    private void hide(Actor actor) {
        actor.getActions().clear();
        actor.addAction(sequence(Actions.fadeOut(0.25f, Interpolation.fade), Actions.hide()));
    }

    public void showConfirmExit() {
        show(confirmWindow, 0.25f);
    }

    private void show(Actor actor, float time) {
        actor.getActions().clear();
        actor.addAction(sequence(Actions.alpha(0), Actions.show(), Actions.fadeIn(time, Interpolation.fade)));
    }

    @Override
    public void render(float deltaTime) {
        stage.getViewport().apply();
        float worldHeight = stage.getViewport().getWorldHeight();
        renderRunHud(worldHeight);
        stage.draw();
    }

    private void renderRunHud(float worldHeight) {
        if (runState == null) return;
        ToothHealth toothHealth = runState.getToothHealth();
        Batch batch = stage.getBatch();
        batch.setProjectionMatrix(stage.getViewport().getCamera().combined);
        batch.setColor(Color.WHITE);
        batch.begin();
        float size = 24, gap = 6, x = 12, y = worldHeight - 12 - size;
        for (int i = 0; i < toothHealth.getContainers(); i++) {
            int halves = Math.max(0, Math.min(2, toothHealth.getNormalHalves() - i * 2));
            float slotX = x + i * (size + gap);
            if (halves == 1) batch.draw(toothSprites.get(0, false), slotX, y, size, size);
            batch.draw(toothSprites.get(halves, false), slotX, y, size, size);
        }
        int cariesSpaces = (toothHealth.getCariesHalves() + 1) / 2;
        for (int i = 0; i < cariesSpaces; i++) {
            int halves = Math.min(2, toothHealth.getCariesHalves() - i * 2);
            batch.draw(toothSprites.get(halves, true),
                    x + (toothHealth.getContainers() + i) * (size + gap), y, size, size);
        }
        float sodaY = y - gap - size;
        batch.draw(sodaIcon, x, sodaY, size, size);
        Color previousColor = new Color(messageFont.getColor());
        messageFont.setColor(Color.WHITE);
        messageFont.draw(batch, Integer.toString(runState.getSodaCount()), x + size,
                sodaY + (size + messageFont.getCapHeight()) / 2f);
        messageFont.setColor(previousColor);
        batch.end();
    }

    @Override
    public void dispose() {
        stage.dispose();
    }

    @Override
    public void notifyState(GameState state) {
        switch (state) {
            case IN_GAME:
                hideConfirmExit();
                hide(pauseTable);
                hide(loseTable);
                ActivityManager.INSTANCE.showBannerAd(false);
                break;
            case PAUSE:
                show(pauseTable, 0.25f);
                hide(loseTable);
                ActivityManager.INSTANCE.showBannerAd(true);
                break;
            case LOSE:
                hide(pauseTable);
                show(loseTable, 0.5f);
                ActivityManager.INSTANCE.showBannerAd(true);
                break;
        }
    }

    public Stage getStage() {
        return stage;
    }

    public void resize() {
        pauseTable.invalidateHierarchy();
        loseTable.invalidateHierarchy();
        confirmWindow.invalidateHierarchy();
    }
}
