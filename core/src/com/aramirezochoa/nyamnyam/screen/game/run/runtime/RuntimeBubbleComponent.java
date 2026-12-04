package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.aramirezochoa.nyamnyam.Constant;
import com.badlogic.gdx.math.Vector2;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.BUBBLE_BURST_IMPACT_SPEED;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.BUBBLE_IMPULSE_DAMPING_PER_SECOND;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.BUBBLE_MAX_PUSH_SPEED;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.BUBBLE_PRESSURE_GAIN_PER_SECOND;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.BUBBLE_PRESSURE_THRESHOLD;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.BUBBLE_BLOCKED_PRESSURE_GAIN_PER_SECOND;

/** Physical and environmental state for an actor-runtime bubble. */
public final class RuntimeBubbleComponent implements RuntimeComponent {
    private RuntimeBubbleContent content;
    private final Vector2 impulse = new Vector2();
    private final Vector2 steering = new Vector2();
    private float pressure;
    private float elapsedLifetime;
    private boolean burstRequested;
    private boolean bursting;
    private float burstElapsed;

    public RuntimeBubbleComponent(RuntimeBubbleContent content) {
        if (content == null) throw new IllegalArgumentException("Bubble content is required");
        this.content = content;
    }

    public RuntimeBubbleContent getContent() { return content; }
    public void setContent(RuntimeBubbleContent content) {
        if (content == null) throw new IllegalArgumentException("Bubble content is required");
        this.content = content;
    }
    public Vector2 getImpulse() { return impulse; }
    public float getPressure() { return pressure; }
    public float getElapsedLifetime() { return elapsedLifetime; }
    public boolean isBurstRequested() { return burstRequested; }
    public boolean isBursting() { return bursting; }
    public float getBurstElapsed() { return burstElapsed; }
    public boolean isBurstFinished() { return bursting && burstElapsed >= Constant.EXPLODE_TIME; }

    public void addPressure(float amount) { pressure = Math.max(0, pressure + amount); }
    public void press(float deltaTime, float impactSpeed, boolean blocked) {
        pressure += deltaTime * (blocked ? BUBBLE_BLOCKED_PRESSURE_GAIN_PER_SECOND
                : BUBBLE_PRESSURE_GAIN_PER_SECOND);
        if (impactSpeed >= BUBBLE_BURST_IMPACT_SPEED || pressure >= BUBBLE_PRESSURE_THRESHOLD) {
            requestBurst();
        }
    }
    public void relaxPressure(float amount) { pressure = Math.max(0, pressure - Math.max(0, amount)); }
    public void advance(float deltaTime) {
        float amount = Math.max(0, deltaTime);
        if (bursting) burstElapsed += amount;
        else elapsedLifetime += amount;
    }
    public void requestBurst() { burstRequested = true; }
    public void push(float x, float y) { impulse.set(x, y).limit(BUBBLE_MAX_PUSH_SPEED); }
    public void dampImpulse(float deltaTime) {
        impulse.scl(Math.max(0, 1 - BUBBLE_IMPULSE_DAMPING_PER_SECOND * deltaTime));
    }
    public Vector2 getSteering() { return steering; }
    public void beginBurst() {
        burstRequested = false;
        bursting = true;
        burstElapsed = 0;
    }

}
