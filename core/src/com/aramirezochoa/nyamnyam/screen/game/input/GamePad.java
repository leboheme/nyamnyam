package com.aramirezochoa.nyamnyam.screen.game.input;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.viewport.ExtendViewport;
import com.aramirezochoa.nyamnyam.Constant;
import com.aramirezochoa.nyamnyam.media.MediaManager;
import com.aramirezochoa.nyamnyam.screen.game.GameScreen;

/** Touch directions and independent action/jump buttons in the HUD viewport. */
public class GamePad extends InputAdapter implements GameScreen.GameScreenComponent {
    private final SpriteBatch batch = new SpriteBatch();
    private final ExtendViewport viewport;
    private final Vector3 coords = new Vector3();
    private final Button leftButton, rightButton, actionButton, jumpButton;
    private final Button[] buttons;

    public GamePad(MediaManager mediaManager, final PlayerActions actions, ExtendViewport viewport) {
        this.viewport = viewport;
        TextureAtlas atlas = mediaManager.get("data/game/gui.atlas");
        TextureRegion normal = atlas.findRegion("BUTTON", 0), pressed = atlas.findRegion("BUTTON", 1);
        leftButton = new Button(normal, pressed) { @Override public void execute() { actions.left(); } };
        rightButton = new Button(normal, pressed) { @Override public void execute() { actions.right(); } };
        actionButton = new Button(normal, pressed) { @Override public void execute() { actions.action(); } };
        jumpButton = new Button(normal, pressed) { @Override public void execute() { actions.jump(); } };
        buttons = new Button[] {leftButton, rightButton, actionButton, jumpButton};
        layoutControls();
    }

    public void update(float deltaTime) {
        for (Button button : buttons) button.update();
    }

    @Override public void render(float deltaTime) {
        viewport.apply();
        batch.setProjectionMatrix(viewport.getCamera().combined);
        batch.begin();
        for (Button button : buttons) {
            batch.draw(button.pointer >= 0 ? button.pressedTexture : button.normalTexture,
                    button.x, button.y, button.width, button.height);
        }
        batch.end();
    }

    @Override public void dispose() {
        batch.dispose();
    }

    public void layoutControls() {
        float offset = viewport.getWorldWidth() - Constant.SCREEN_WIDTH;
        leftButton.layout(8, 8, 80, 80, Constant.GAME_BUTTON_PAD_WIDTH, Constant.GAME_BUTTON_PAD_HEIGHT);
        rightButton.layout(96, 8, 80, 80, Constant.GAME_BUTTON_PAD_WIDTH, Constant.GAME_BUTTON_PAD_HEIGHT);
        actionButton.layout(176 + offset, 8, 80, 80, Constant.GAME_BUTTON_PAD_WIDTH, Constant.GAME_BUTTON_PAD_HEIGHT);
        jumpButton.layout(264 + offset, 8, 80, 80, Constant.GAME_BUTTON_PAD_WIDTH, Constant.GAME_BUTTON_PAD_HEIGHT);
    }

    public interface PlayerActions {
        void left();
        void right();
        void action();
        void jump();
    }

    @Override public boolean touchDown(int x, int y, int pointer, int button) {
        checkCoordinates(x, y, pointer);
        return false;
    }

    @Override public boolean touchDragged(int x, int y, int pointer) {
        checkCoordinates(x, y, pointer);
        return false;
    }

    @Override public boolean touchUp(int x, int y, int pointer, int button) {
        for (Button candidate : buttons) if (candidate.pointer == pointer) candidate.pointer = -1;
        return false;
    }

    private void checkCoordinates(int x, int y, int pointer) {
        coords.set(x, y, 0);
        viewport.unproject(coords);
        for (Button button : buttons) {
            boolean inside = button.bounds.contains(coords.x, coords.y);
            if (button.pointer == pointer && !inside) button.pointer = -1;
            if (inside && (button.pointer < 0 || button.pointer == pointer)) button.pointer = pointer;
        }
    }

    private abstract class Button {
        final TextureRegion normalTexture, pressedTexture;
        final Rectangle bounds = new Rectangle();
        float x, y, width, height;
        int pointer = -1;
        final Vector3 touch = new Vector3();

        Button(TextureRegion normal, TextureRegion pressed) {
            normalTexture = normal;
            pressedTexture = pressed;
        }

        abstract void execute();

        void update() {
            if (pointer < 0) return;
            touch.set(Gdx.input.getX(pointer), Gdx.input.getY(pointer), 0);
            viewport.unproject(touch);
            if (!Gdx.input.isTouched(pointer) || !bounds.contains(touch.x, touch.y)) {
                pointer = -1;
                return;
            }
            execute();
        }

        void layout(float x, float y, float width, float height, float hitWidth, float hitHeight) {
            this.x = x;
            this.y = y;
            this.width = width;
            this.height = height;
            bounds.set(x - (hitWidth - width) / 2f, y, hitWidth, hitHeight);
        }
    }
}
