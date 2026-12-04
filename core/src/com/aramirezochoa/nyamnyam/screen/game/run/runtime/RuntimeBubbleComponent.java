package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.aramirezochoa.nyamnyam.Constant;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomMaterial;
import com.badlogic.gdx.math.Vector2;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.BUBBLE_IMPULSE_DAMPING_PER_SECOND;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.BUBBLE_COLD_SECONDS;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.BUBBLE_HOT_SECONDS;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.BUBBLE_WARM_SECONDS;

/** Physical and environmental state for an actor-runtime bubble. */
public final class RuntimeBubbleComponent implements RuntimeContactHandler {
    private RuntimeBubbleContent content;
    private final Vector2 impulse = new Vector2();
    private final Vector2 steering = new Vector2();
    private float elapsedLifetime;
    private boolean burstRequested;
    private boolean bursting;
    private float burstElapsed;
    private RuntimeActor actor;

    public RuntimeBubbleComponent(RuntimeBubbleContent content) {
        if (content == null) throw new IllegalArgumentException("Bubble content is required");
        this.content = content;
    }

    @Override public void init(RuntimeActor actor) { this.actor = actor; }

    @Override public void update(float deltaTime) {
        advance(deltaTime);
        if (isBurstFinished() || !bursting && elapsedLifetime >= BUBBLE_COLD_SECONDS
                + BUBBLE_WARM_SECONDS + BUBBLE_HOT_SECONDS) actor.getLifecycle().requestRemoval();
    }

    public RuntimeBubbleContent getContent() { return content; }
    public void setContent(RuntimeBubbleContent content) {
        if (content == null) throw new IllegalArgumentException("Bubble content is required");
        this.content = content;
    }
    public Vector2 getImpulse() { return impulse; }
    public float getElapsedLifetime() { return elapsedLifetime; }
    public boolean isBurstRequested() { return burstRequested; }
    public boolean isBursting() { return bursting; }
    public float getBurstElapsed() { return burstElapsed; }
    public boolean isBurstFinished() { return bursting && burstElapsed >= Constant.EXPLODE_TIME; }

    @Override public void onContact(RuntimeActor other, boolean otherRebounded) {
        if (burstRequested || bursting || otherRebounded
                || other.getComponent(RuntimeBubbleComponent.class) != null) return;
        RuntimeCombatComponent combat = other.getComponent(RuntimeCombatComponent.class);
        if (combat != null) combat.receiveBubbleHit(actor);
        requestBurst();
    }

    public void advance(float deltaTime) {
        float amount = Math.max(0, deltaTime);
        if (bursting) burstElapsed += amount;
        else elapsedLifetime += amount;
    }
    public void requestBurst() {
        burstRequested = true;
        actor.getCollision().material = RoomMaterial.DEFAULT;
    }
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
