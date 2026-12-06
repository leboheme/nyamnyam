package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.aramirezochoa.nyamnyam.screen.game.run.RunSurvivalService;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.Array;
import java.util.function.Consumer;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.BASIC_ENEMY_DAMAGE_HALVES;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.CREATURE_ANGER_DAMAGE_HALVES;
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
    private final Rectangle attackBounds = new Rectangle();
    private final Rectangle hurtBounds = new Rectangle();
    private final Rectangle burstZone = new Rectangle();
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

    /** Resolves this activation at the source's current position and returns effects accepted. */
    public int resolveAttack(RuntimeActor source, RuntimeAttackComponent attack) {
        if (!attack.hasContactsRemaining() || !source.getLifecycle().isActive() || !source.getCollision().active
                || !attack.copyActiveBounds(source, attackBounds)) return 0;

        Array<RuntimeActor> actors = RuntimeExecutionContext.currentWorld().getActors();
        int accepted = 0;
        for (int i = 0; i < actors.size && attack.hasContactsRemaining(); i++) {
            RuntimeActor target = actors.get(i);
            if (canReceiveImpact(source, target) && attack.canContact(target)
                    && overlapsHurtbox(target, attack.minOverlap())
                    && attack.deliverContact(source, target)) {
                accepted++;
            }
        }
        return accepted;
    }

    private boolean overlapsHurtbox(RuntimeActor target, float minOverlap) {
        RuntimeHurtboxes hurtboxes = target.getComponent(RuntimeHurtboxes.class);
        for (int i = 0; i < hurtboxes.size(); i++) {
            hurtboxes.copyWorldBounds(target, i, hurtBounds);
            float width = Math.min(attackBounds.x + attackBounds.width, hurtBounds.x + hurtBounds.width)
                    - Math.max(attackBounds.x, hurtBounds.x);
            float height = Math.min(attackBounds.y + attackBounds.height, hurtBounds.y + hurtBounds.height)
                    - Math.max(attackBounds.y, hurtBounds.y);
            if (width > 0 && height > 0
                    && width * height > minOverlap * Math.min(attackBounds.area(), hurtBounds.area())) return true;
        }
        return false;
    }

    /** Delivers an impact to an actor with active vulnerable zones. */
    public boolean hit(RuntimeActor attacker, RuntimeActor target, int damageHalves) {
        return hit(attacker, target, damageHalves, false);
    }

    /** Records a disturbance without applying damage or requesting a state transition. */
    public boolean disturb(RuntimeActor source, RuntimeActor target) {
        if (!canReceiveImpact(source, target)) return false;
        RuntimeCombatComponent combat = target.getComponent(RuntimeCombatComponent.class);
        return combat != null && combat.receiveDisturbance(source);
    }

    /** Attempts to stun a vulnerable target for a duration in seconds. */
    public boolean stun(RuntimeActor source, RuntimeActor target, float seconds) {
        if (!Float.isFinite(seconds) || seconds <= 0 || !canReceiveImpact(source, target)) return false;
        RuntimeCombatComponent combat = target.getComponent(RuntimeCombatComponent.class);
        return combat != null && combat.receiveStun(seconds);
    }

    private boolean hit(RuntimeActor attacker, RuntimeActor target, int damageHalves, boolean lethalToCreatures) {
        if (damageHalves < 0 || !canReceiveImpact(attacker, target)) return false;
        if (target.getComponent(RuntimePlayerComponent.class) != null) {
            if (damageHalves == 0) return false;
            RuntimeAngerComponent anger = attacker.getComponent(RuntimeAngerComponent.class);
            if (anger != null && anger.isAngry()) damageHalves = Math.max(damageHalves, CREATURE_ANGER_DAMAGE_HALVES);
            return survival.hit(target, damageHalves);
        }
        RuntimeCombatComponent combat = target.getComponent(RuntimeCombatComponent.class);
        if (combat == null) return false;
        if (lethalToCreatures && combat.requestDefeat(attacker)) return true;
        return combat.receiveHit(attacker);
    }

    private boolean canReceiveImpact(RuntimeActor source, RuntimeActor target) {
        if (source == target || !source.getLifecycle().isActive() || !target.getLifecycle().isActive()
                || !target.getCollision().active) return false;
        RuntimeHurtboxes hurtboxes = target.getComponent(RuntimeHurtboxes.class);
        return hurtboxes != null && hurtboxes.isEnabled(target);
    }

    /** Hits every vulnerable actor reached by the burst once. */
    public void burst(RuntimeWorld world, RuntimeActor source, float radius) {
        Rectangle body = source.getCollision().bounds;
        float x = body.x + body.width / 2, y = body.y + body.height / 2;
        bursts.add(new Burst(x, y, radius));
        for (RuntimeActor target : world.getActors()) {
            RuntimeHurtboxes hurtboxes = target.getComponent(RuntimeHurtboxes.class);
            if (hurtboxes == null || !hurtboxes.isEnabled(target)) continue;
            for (int i = 0; i < hurtboxes.size(); i++) {
                hurtboxes.copyWorldBounds(target, i, burstZone);
                if (reaches(x, y, radius, burstZone)) {
                    hit(source, target, BASIC_ENEMY_DAMAGE_HALVES, true);
                    break;
                }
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
