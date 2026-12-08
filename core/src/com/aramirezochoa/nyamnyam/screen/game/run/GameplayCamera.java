package com.aramirezochoa.nyamnyam.screen.game.run;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.viewport.FitViewport;

import static com.aramirezochoa.nyamnyam.Constant.GAMEPLAY_VERTICAL_MARGIN;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.CAMERA_CATCHUP_PER_SECOND;

/** Owns the gameplay viewport and keeps the camera inside the current room bounds. */
public class GameplayCamera {

    private final OrthographicCamera camera;
    private final FitViewport viewport;
    private boolean positioned;
    private final Vector2 transitStart = new Vector2();
    private boolean trackingTransit;

    public GameplayCamera(float width, float height) {
        camera = new OrthographicCamera(width, height);
        viewport = new FitViewport(width, height, camera);
        viewport.update(Gdx.graphics.getWidth(), Gdx.graphics.getHeight(), true);
    }

    public void followTransit(float targetX, float targetY, float worldWidth, float worldHeight, float progress) {
        if (!trackingTransit) transitStart.set(camera.position.x, camera.position.y);
        float x = clampToRoom(targetX, worldWidth, camera.viewportWidth, 0f);
        float y = clampToRoom(targetY, worldHeight, camera.viewportHeight, GAMEPLAY_VERTICAL_MARGIN);
        float eased = Interpolation.smooth.apply(progress);
        camera.position.set(MathUtils.lerp(transitStart.x, x, eased),
                MathUtils.lerp(transitStart.y, y, eased), 0);
        trackingTransit = progress < 1f;
        positioned = true;
        camera.update();
    }

    public void follow(float targetX, float targetY, float worldWidth, float worldHeight,
                       float movementSpeed, float deltaTime) {
        trackingTransit = false;
        float x = clampToRoom(targetX, worldWidth, camera.viewportWidth, 0f);
        float y = clampToRoom(targetY, worldHeight, camera.viewportHeight, GAMEPLAY_VERTICAL_MARGIN);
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

    private float clampToRoom(float target, float worldSize, float viewportSize, float margin) {
        float half = viewportSize / 2f;
        return worldSize + 2 * margin <= viewportSize ? worldSize / 2f
                : MathUtils.clamp(target, half - margin, worldSize + margin - half);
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
