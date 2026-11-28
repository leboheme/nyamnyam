package com.aramirezochoa.nyamnyam.screen.game.core.entity.bubble;

import com.aramirezochoa.nyamnyam.Constant;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.EntityFactory;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.projectile.ProjectileType;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.state.EntityState;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.state.EntityStateFactory;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.EntityType;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.Entity;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.avatar.GameWrapperAssistant;
import com.badlogic.gdx.math.Vector2;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.avatar.enemy.Enemy;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.avatar.types.DirectionType;
import com.aramirezochoa.nyamnyam.screen.game.core.GameplayContext;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.*;

/** Bubble used by the JSON room runtime, optionally carrying an enemy. */
public class Bubble extends Entity {

    public enum Content { EMPTY, SPIKES, TORNADO }
    private Content content = Content.EMPTY;

    public void setContent(Content content) { this.content = content; }

    private enum BubbleType implements EntityType {
        BUBBLE;
        @Override public Vector2 getDimension() { return Constant.CANDY_DIMENSION; }
    }

    private final FloatingState floatingState = new FloatingState();
    private Enemy capturedEnemy;
    private float pressure;
    private boolean burstRequested;
    private final Vector2 impulse = new Vector2();
    private final Vector2 steering = new Vector2();

    public void init(float x, float y, DirectionType lookingAt, GameplayContext context) {
        content = Content.EMPTY;
        impulse.setZero();
        pressure = 0;
        burstRequested = false;
        super.init(BubbleType.BUBBLE, x, y, lookingAt, context);
        initBoxes();
        updateBoxes();
    }

    @Override
    protected EntityState getInitialState() {
        floatingState.reset();
        return floatingState;
    }

    // Reuse the existing AIR atlas frames without identifying the entity as food.
    @Override protected String getStatusCode() {
        if (currentState != floatingState || content == Content.EMPTY) return "AIR_" + currentState.getCode();
        // The legacy spikes atlas only provides the cold animation.
        return "AIR_" + content.name() + "_" + (content == Content.SPIKES ? "RAISE_COLD" : currentState.getCode());
    }

    @Override protected void checkCollisions() { }
    @Override public void dampVelocity() { }
    @Override protected boolean isLoopAnimation() { return true; }

    public void push(float x, float y) {
        impulse.set(x, y).limit(BUBBLE_MAX_PUSH_SPEED);
    }

    public boolean isBurstRequested() { return burstRequested; }

    public void relaxPressure(float deltaTime) {
        pressure = Math.max(0, pressure - BUBBLE_PRESSURE_RELAXATION_PER_SECOND * deltaTime);
    }

    public void press(float deltaTime, float impactSpeed, boolean blocked) {
        // Gain competes with this frame's relaxation; rates are tuned together.
        pressure += deltaTime * (blocked ? BUBBLE_BLOCKED_PRESSURE_GAIN_PER_SECOND : BUBBLE_PRESSURE_GAIN_PER_SECOND);
        if (impactSpeed >= BUBBLE_BURST_IMPACT_SPEED || pressure >= BUBBLE_PRESSURE_THRESHOLD) burst();
    }

    private class FloatingState extends EntityState {
        private float elapsed;

        @Override public boolean update(float deltaTime) {
            if (burstRequested) return false;
            elapsed += deltaTime;
            float lifetime = BUBBLE_COLD_SECONDS + BUBBLE_WARM_SECONDS + BUBBLE_HOT_SECONDS;
            if (elapsed >= lifetime) {
                expire();
                return false;
            }
            acceleration.set(0, -Constant.GRAVITY.y);
            parent.getBubbleAttractionService().setVelocity(getId(), position.x + dimension.x / 2,
                    position.y + dimension.y / 2, steering);
            steering.add(impulse).limit(BUBBLE_MAX_PUSH_SPEED);
            setMovementX(steering.x);
            setMovementY(steering.y);
            GameWrapperAssistant.updateEntity(Bubble.this, deltaTime, true,
                    parent.getBubbleAttractionService().getBaseSpeed());
            impulse.scl(Math.max(0, 1 - BUBBLE_IMPULSE_DAMPING_PER_SECOND * deltaTime));
            return false;
        }

        @Override public String getCode() {
            return elapsed < BUBBLE_COLD_SECONDS ? "RAISE_COLD"
                    : elapsed < BUBBLE_COLD_SECONDS + BUBBLE_WARM_SECONDS ? "RAISE_WARM" : "RAISE_HOT";
        }

        @Override public void reset() {
            elapsed = 0;
        }
    }

    public boolean capture(Enemy enemy) {
        if (capturedEnemy != null || !isEnabled() || !enemy.isEnabled() || enemy.isBoss()) {
            return false;
        }
        capturedEnemy = enemy;
        if (getMotion() != null && enemy.getMotion() != null) {
            getMotion().addImpulse(velocity, enemy.getMotion().getInertiaX(), enemy.getMotion().getInertiaY());
        }
        enemy.captureInBubble();
        updateCapturedPosition();
        return true;
    }

    public boolean hasCapturedEnemy() {
        return capturedEnemy != null;
    }

    @Override
    protected void updateBoxes() {
        super.updateBoxes();
        updateCapturedPosition();
    }

    @Override
    public void render(Batch batch) {
        super.render(batch);
        if (capturedEnemy != null) {
            capturedEnemy.render(batch);
        }
    }

    /** Any genuine burst is propagated by the runtime, irrespective of its source. */
    public void burst() {
        if (isEnabled()) burstRequested = true;
    }

    public void resolveBurst() {
        if (!isEnabled()) return;
        setEnabled(false);
        burstRequested = false;
        if (content != Content.EMPTY && parent.getEntityWorld().getMainAvatar() != null) {
            ProjectileType attack = content == Content.SPIKES
                    ? ProjectileType.SPIKE_BALL
                    : ProjectileType.TORNADO;
            parent.addProjectile(EntityFactory.projectile(
                    attack, this, parent.getEntityWorld().getMainAvatar(), true, false));
        }
        Enemy enemy = capturedEnemy;
        capturedEnemy = null;
        if (enemy != null) parent.getCombatService().defeat(enemy);
        setCurrentState(EntityStateFactory.explode(this, false));
    }

    private void expire() {
        setEnabled(false);
        releaseCapturedEnemy();
        die();
    }

    @Override
    public void remove() {
        parent.getEntityWorld().removeBubble(this);
        releaseCapturedEnemy();
        super.remove();
    }

    @Override
    public void reset() {
        if (capturedEnemy != null) {
            capturedEnemy.free();
            capturedEnemy = null;
        }
        super.reset();
    }

    private void releaseCapturedEnemy() {
        if (capturedEnemy != null) {
            Enemy enemy = capturedEnemy;
            capturedEnemy = null;
            parent.getCombatService().release(enemy, position.x + (dimension.x - enemy.dimension.x) / 2,
                    position.y + (dimension.y - enemy.dimension.y) / 2, getLookingAt());
            if (getMotion() != null && enemy.getMotion() != null) {
                enemy.getMotion().addImpulse(enemy.velocity, getMotion().getInertiaX(), getMotion().getInertiaY());
            }
        }
    }

    private void updateCapturedPosition() {
        if (capturedEnemy != null) {
            capturedEnemy.setPosition(position.x + (dimension.x - capturedEnemy.dimension.x) / 2,
                    position.y + (dimension.y - capturedEnemy.dimension.y) / 2);
        }
    }
}
