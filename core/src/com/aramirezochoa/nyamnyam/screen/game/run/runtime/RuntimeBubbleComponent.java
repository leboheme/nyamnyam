package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.badlogic.gdx.math.Vector2;

/** Physical and environmental state for an actor-runtime bubble. */
public final class RuntimeBubbleComponent implements RuntimeComponent {
    private RuntimeBubbleContent content;
    private final Vector2 impulse = new Vector2();
    private float pressure;
    private float elapsedLifetime;
    private boolean burstRequested;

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

    public void addPressure(float amount) { pressure = Math.max(0, pressure + amount); }
    public void relaxPressure(float amount) { pressure = Math.max(0, pressure - Math.max(0, amount)); }
    public void advance(float deltaTime) { elapsedLifetime += Math.max(0, deltaTime); }
    public void requestBurst() { burstRequested = true; }

}
