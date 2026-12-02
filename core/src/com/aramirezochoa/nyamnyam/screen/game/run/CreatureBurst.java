package com.aramirezochoa.nyamnyam.screen.game.run;

import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.WALKER_BURST_VISUAL_SECONDS;

/** Brief visual for an instantaneous circular creature attack; it has no physical body. */
public final class CreatureBurst {
    private final float x, y, radius;
    private float elapsed;

    CreatureBurst(float x, float y, float radius) {
        this.x = x;
        this.y = y;
        this.radius = radius;
    }

    /** A body is reached when its closest point falls inside the circle. */
    public static boolean reaches(float x, float y, float radius, Rectangle body) {
        float nearestX = MathUtils.clamp(x, body.x, body.x + body.width);
        float nearestY = MathUtils.clamp(y, body.y, body.y + body.height);
        float dx = x - nearestX, dy = y - nearestY;
        return dx * dx + dy * dy <= radius * radius;
    }

    boolean update(float deltaTime) {
        elapsed += deltaTime;
        return elapsed >= WALKER_BURST_VISUAL_SECONDS;
    }

    void render(ShapeRenderer renderer) {
        float progress = Math.min(1, elapsed / WALKER_BURST_VISUAL_SECONDS);
        renderer.setColor(1f, 0.35f, 0.1f, 1f);
        renderer.circle(x, y, radius, 28);
        renderer.setColor(1f, 0.82f, 0.25f, 1f);
        renderer.circle(x, y, radius * (0.25f + progress * 0.75f), 28);
    }
}
