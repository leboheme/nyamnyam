package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.aramirezochoa.nyamnyam.screen.game.run.RunSurvivalService;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.Array;
import java.util.function.Consumer;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.WALKER_BURST_VISUAL_SECONDS;

/** Resolves attacks between actors belonging to one area. */
public final class RuntimeCombatSystem {
    private static final class Burst {
        float x, y, radius, elapsed;
        Burst(float x, float y, float radius) {
            this.x = x; this.y = y; this.radius = radius;
        }
    }

    private final RunSurvivalService survival;
    private final Consumer<RuntimeActor> rewardDefeat;
    private final Array<Burst> bursts = new Array<Burst>();
    private final ShapeRenderer renderer = new ShapeRenderer();

    public RuntimeCombatSystem(RunSurvivalService survival, Consumer<RuntimeActor> rewardDefeat) {
        this.survival = survival;
        this.rewardDefeat = rewardDefeat;
    }

    public static boolean reaches(float x, float y, float radius, Rectangle body) {
        float nearestX = MathUtils.clamp(x, body.x, body.x + body.width);
        float nearestY = MathUtils.clamp(y, body.y, body.y + body.height);
        float dx = x - nearestX, dy = y - nearestY;
        return dx * dx + dy * dy <= radius * radius;
    }

    /** Applies ordinary damage to one target confirmed by the attacker's behavior. */
    public boolean hit(RuntimeActor attacker, RuntimeActor target) {
        if (attacker == target || !attacker.getLifecycle().isActive() || !target.getLifecycle().isActive()
                || !target.getCollision().active) return false;
        if (target.getComponent(RuntimePlayerComponent.class) != null) return survival.hit(target);
        RuntimeCombatComponent combat = target.getComponent(RuntimeCombatComponent.class);
        return combat != null && combat.receiveDamage(attacker);
    }

    /** Every active actor in the blast receives one hit, except its source. */
    public void burst(RuntimeWorld world, RuntimeActor source, float radius) {
        Rectangle body = source.getCollision().bounds;
        float x = body.x + body.width / 2, y = body.y + body.height / 2;
        bursts.add(new Burst(x, y, radius));
        for (RuntimeActor target : world.getActors()) {
            if (target == source || !target.getLifecycle().isActive() || !target.getCollision().active
                    || !reaches(x, y, radius, target.getCollision().bounds)) continue;
            if (target.getComponent(RuntimePlayerComponent.class) != null) survival.hit(target);
            else {
                RuntimeCombatComponent combat = target.getComponent(RuntimeCombatComponent.class);
                if (combat != null) combat.receiveHit(source);
            }
        }
    }

    public void update(RuntimeWorld world, float deltaTime) {
        for (int i = world.getActors().size - 1; i >= 0; i--) {
            RuntimeActor actor = world.getActors().get(i);
            RuntimeCombatComponent combat = actor.getComponent(RuntimeCombatComponent.class);
            if (combat == null || !combat.consumeDefeatRequest()) continue;
            rewardDefeat.accept(actor);
            actor.getLifecycle().requestRemoval();
        }
        for (int i = bursts.size - 1; i >= 0; i--) {
            if ((bursts.get(i).elapsed += deltaTime) >= WALKER_BURST_VISUAL_SECONDS) bursts.removeIndex(i);
        }
    }

    public void render(Matrix4 projection) {
        if (bursts.size == 0) return;
        renderer.setProjectionMatrix(projection);
        renderer.begin(ShapeRenderer.ShapeType.Line);
        for (Burst burst : bursts) {
            renderer.setColor(1f, 0.35f, 0.1f, 1f);
            renderer.circle(burst.x, burst.y, burst.radius, 28);
            renderer.setColor(1f, 0.82f, 0.25f, 1f);
            renderer.circle(burst.x, burst.y,
                    burst.radius * (0.25f + burst.elapsed / WALKER_BURST_VISUAL_SECONDS * 0.75f), 28);
        }
        renderer.end();
    }

    public void dispose() { renderer.dispose(); }
}
