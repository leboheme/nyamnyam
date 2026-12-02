package com.aramirezochoa.nyamnyam.screen.game.run;

import com.aramirezochoa.nyamnyam.screen.game.core.entity.avatar.Avatar;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.*;

/** A separated soul references its live body; it never owns or frees the pooled enemy. */
final class SeparatedSoul {
    final CombatResident host;
    final Avatar enemy;
    final Rectangle bounds;
    private final BubbleTerrain terrain;
    private final float extractionX, extractionY;
    private float elapsed, extractionProgress, floatOffset;
    private float whipElapsed;
    private boolean devoured;

    SeparatedSoul(CombatResident host, float direction, int tileSize, BubbleTerrain terrain) {
        this.host = host;
        this.enemy = host.getBody();
        Avatar enemy = this.enemy;
        this.terrain = terrain;
        float size = Math.min(SOUL_SIZE, Math.min(enemy.box.width, enemy.box.height));
        bounds = new Rectangle(enemy.box.x + (enemy.box.width - size) / 2,
                enemy.box.y + (enemy.box.height - size) / 2, size, size);
        extractionX = direction * tileSize * SOUL_EXTRACTION_TILES;
        extractionY = tileSize * SOUL_EXTRACTION_TILES;
    }

    void update(float deltaTime) {
        elapsed += deltaTime;
        float progress = Math.min(1, elapsed / SOUL_EXTRACTION_SECONDS);
        // Ease out: the first frames carry the impulse; terrain clips each component.
        float eased = 1 - (1 - progress) * (1 - progress);
        float dx = extractionX * (eased - extractionProgress);
        float dy = extractionY * (eased - extractionProgress);
        extractionProgress = eased;
        int steps = Math.max(1, (int) Math.ceil(Math.max(Math.abs(dx), Math.abs(dy)) / 2));
        for (int i = 0; i < steps; i++) {
            if (terrain.canOccupy(bounds.x + dx / steps, bounds.y, bounds.width, bounds.height)) bounds.x += dx / steps;
            if (terrain.canOccupy(bounds.x, bounds.y + dy / steps, bounds.width, bounds.height)) bounds.y += dy / steps;
        }
        float bob = MathUtils.sin(elapsed * 4) * SOUL_FLOAT_AMPLITUDE;
        floatOffset = terrain.canOccupy(bounds.x, bounds.y + bob, bounds.width, bounds.height) ? bob : 0;
    }

    boolean isExpired() { return elapsed >= SOUL_SEPARATION_SECONDS; }
    boolean isDevoured() { return devoured; }
    void devour() { devoured = true; }
    boolean updateWhip(float deltaTime) {
        whipElapsed += deltaTime;
        return whipElapsed >= SOUL_WHIP_SECONDS;
    }

    void render(ShapeRenderer shapes) {
        float bodyX = enemy.box.x + enemy.box.width / 2;
        float bodyY = enemy.box.y + enemy.box.height / 2;
        float soulX = bounds.x + bounds.width / 2;
        float soulY = bounds.y + bounds.height / 2 + floatOffset;
        float remaining = devoured ? Math.max(0, 1 - whipElapsed / SOUL_WHIP_SECONDS) : 1;
        shapes.setColor(0.45f, 0.78f, 0.9f, 1);
        // A slack visual tether, never a physical distance constraint.
        float lastX = bodyX, lastY = bodyY;
        for (int i = 1; i <= 12; i++) {
            float t = i / 12f * remaining;
            float x = MathUtils.lerp(bodyX, soulX, t);
            float y = MathUtils.lerp(bodyY, soulY, t) - MathUtils.sin(t * MathUtils.PI) * 3 * remaining;
            shapes.rectLine(lastX, lastY, x, y, 1.2f);
            lastX = x;
            lastY = y;
        }
        if (devoured) return;
        shapes.setColor(0.65f, 0.88f, 0.96f, 1);
        shapes.ellipse(bounds.x, bounds.y + floatOffset + bounds.height * 0.25f,
                bounds.width, bounds.height * 0.75f, 16);
        shapes.rect(bounds.x, bounds.y + floatOffset + 2, bounds.width, bounds.height / 2);
        for (int i = 0; i < 3; i++) {
            float x = bounds.x + i * bounds.width / 3;
            shapes.triangle(x, bounds.y + floatOffset + 3,
                    x + bounds.width / 6, bounds.y + floatOffset,
                    x + bounds.width / 3, bounds.y + floatOffset + 3);
        }
        shapes.setColor(0.15f, 0.28f, 0.35f, 1);
        shapes.ellipse(bounds.x + bounds.width * 0.25f, bounds.y + floatOffset + bounds.height * 0.55f, 1.5f, 3, 8);
        shapes.ellipse(bounds.x + bounds.width * 0.65f, bounds.y + floatOffset + bounds.height * 0.55f, 1.5f, 3, 8);
    }
}
