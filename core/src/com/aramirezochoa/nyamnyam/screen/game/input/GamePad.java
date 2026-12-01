package com.aramirezochoa.nyamnyam.screen.game.input;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.viewport.ExtendViewport;
import com.aramirezochoa.nyamnyam.Constant;
import com.aramirezochoa.nyamnyam.media.MediaManager;
import com.aramirezochoa.nyamnyam.screen.game.GameScreen;
import com.aramirezochoa.nyamnyam.screen.game.core.GameWrapper;

/** Touch directions and independent action/jump buttons in the HUD viewport. */
public class GamePad extends InputAdapter implements GameScreen.GameScreenComponent {
    private final SpriteBatch batch = new SpriteBatch();
    private final ShapeRenderer renderer = new ShapeRenderer();
    private final ExtendViewport viewport;
    private final Vector3 coords = new Vector3();
    private final boolean directionalPad;
    private final Button leftButton, rightButton, upButton, downButton, actionButton, jumpButton;
    private final Button[] buttons;

    public GamePad(MediaManager mediaManager, final PlayerActions actions, ExtendViewport viewport,
                   boolean directionalPad) {
        this.viewport = viewport;
        this.directionalPad = directionalPad;
        TextureAtlas atlas = mediaManager.get("data/game/gui.atlas");
        TextureRegion normal = atlas.findRegion("BUTTON", 0), pressed = atlas.findRegion("BUTTON", 1);
        leftButton = new Button(normal, pressed) { @Override public void execute() { actions.left(); } };
        rightButton = new Button(normal, pressed) { @Override public void execute() { actions.right(); } };
        upButton = new Button(normal, pressed) { @Override public void execute() { actions.up(); } };
        downButton = new Button(normal, pressed) { @Override public void execute() { actions.down(); } };
        actionButton = new Button(normal, pressed) { @Override public void execute() { actions.action(); } };
        jumpButton = new Button(normal, pressed) { @Override public void execute() { actions.jump(); } };
        buttons = directionalPad
                ? new Button[] {leftButton, rightButton, upButton, downButton, actionButton, jumpButton}
                : new Button[] {leftButton, rightButton, actionButton, jumpButton};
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
        if (directionalPad || GameWrapper.debug) {
            renderer.setProjectionMatrix(viewport.getCamera().combined);
            renderer.begin(ShapeRenderer.ShapeType.Line);
            if (directionalPad) {
                renderer.setColor(0.1f, 0.3f, 0.05f, 1);
                drawArrow(leftButton, -1, 0);
                drawArrow(rightButton, 1, 0);
                drawArrow(upButton, 0, 1);
                drawArrow(downButton, 0, -1);
            }
            if (GameWrapper.debug) {
                renderer.setColor(Color.BLUE);
                for (Button button : buttons) {
                    renderer.rect(button.bounds.x, button.bounds.y, button.bounds.width, button.bounds.height);
                }
            }
            renderer.end();
        }
    }

    private void drawArrow(Button button, int dx, int dy) {
        float x = button.x + button.width / 2, y = button.y + button.height / 2;
        renderer.line(x - dx * 10, y - dy * 10, x + dx * 10, y + dy * 10);
        renderer.line(x + dx * 10, y + dy * 10, x + dy * 6, y - dx * 6);
        renderer.line(x + dx * 10, y + dy * 10, x - dy * 6, y + dx * 6);
    }

    @Override public void dispose() {
        batch.dispose();
        renderer.dispose();
    }

    public void layoutControls() {
        float offset = viewport.getWorldWidth() - Constant.SCREEN_WIDTH;
        if (directionalPad) {
            leftButton.layout(8, 56, 48, 48, 48, 48);
            rightButton.layout(104, 56, 48, 48, 48, 48);
            upButton.layout(56, 104, 48, 48, 48, 48);
            downButton.layout(56, 8, 48, 48, 48, 48);
            actionButton.layout(200 + offset, 8, 72, 72, 72, 72);
            jumpButton.layout(280 + offset, 8, 72, 72, 72, 72);
        } else {
            // Legacy TMX keeps its four-button positions, sizes and touch margins.
            leftButton.layout(8, 8, 80, 80, Constant.GAME_BUTTON_PAD_WIDTH, Constant.GAME_BUTTON_PAD_HEIGHT);
            rightButton.layout(96, 8, 80, 80, Constant.GAME_BUTTON_PAD_WIDTH, Constant.GAME_BUTTON_PAD_HEIGHT);
            actionButton.layout(176 + offset, 8, 80, 80, Constant.GAME_BUTTON_PAD_WIDTH, Constant.GAME_BUTTON_PAD_HEIGHT);
            jumpButton.layout(264 + offset, 8, 80, 80, Constant.GAME_BUTTON_PAD_WIDTH, Constant.GAME_BUTTON_PAD_HEIGHT);
        }
    }

    public interface PlayerActions {
        void left();
        void right();
        void up();
        void down();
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
