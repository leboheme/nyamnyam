package com.aramirezochoa.nyamnyam.screen.game.core;

import com.aramirezochoa.nyamnyam.Constant;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.utils.viewport.FitViewport;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.CAMERA_CATCHUP_PER_SECOND;

/** Owns the gameplay viewport and keeps the camera inside the current room bounds. */
public class GameplayCamera {

    private final OrthographicCamera camera;
    private final FitViewport viewport;
    private boolean positioned;

    public GameplayCamera() {
        camera = new OrthographicCamera(Constant.GAMEPLAY_VIEWPORT_WIDTH, Constant.GAMEPLAY_VIEWPORT_HEIGHT);
        viewport = new FitViewport(Constant.GAMEPLAY_VIEWPORT_WIDTH, Constant.GAMEPLAY_VIEWPORT_HEIGHT, camera);
        viewport.update(Gdx.graphics.getWidth(), Gdx.graphics.getHeight(), true);
        camera.setToOrtho(false, Constant.GAMEPLAY_VIEWPORT_WIDTH, Constant.GAMEPLAY_VIEWPORT_HEIGHT);
        camera.update();
    }

    /** Legacy callers retain their immediate camera positioning. */
    public void follow(float targetX, float targetY, float worldWidth, float worldHeight) {
        follow(targetX, targetY, worldWidth, worldHeight, Float.MAX_VALUE, 1f);
    }

    public void follow(float targetX, float targetY, float worldWidth, float worldHeight,
                       float movementSpeed, float deltaTime) {
        float halfWidth = camera.viewportWidth / 2;
        float halfHeight = camera.viewportHeight / 2;
        float x = worldWidth <= camera.viewportWidth ? worldWidth / 2
                : MathUtils.clamp(targetX, halfWidth, worldWidth - halfWidth);
        float y = worldHeight <= camera.viewportHeight ? worldHeight / 2
                : MathUtils.clamp(targetY, halfHeight, worldHeight - halfHeight);
        if (!positioned) {
            camera.position.set(x, y, 0);
            positioned = true;
        } else {
            float dx = x - camera.position.x, dy = y - camera.position.y;
            float distance = (float) Math.sqrt(dx * dx + dy * dy);
            if (distance > 0) {
                float speed = movementSpeed + distance * CAMERA_CATCHUP_PER_SECOND;
                float fraction = Math.min(1, speed * Math.max(0, deltaTime) / distance);
                camera.position.add(dx * fraction, dy * fraction, 0);
            }
        }
        camera.update();
    }

    public void apply() {
        viewport.apply();
        camera.update();
    }

    public void resize(int width, int height) {
        viewport.update(width, height, false);
    }

    public FitViewport getViewport() { return viewport; }

    public OrthographicCamera getCamera() {
        return camera;
    }
}
