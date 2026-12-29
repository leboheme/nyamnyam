package com.aramirezochoa.nyamnyam.screen.game.run.runtime.bubble;

import com.aramirezochoa.nyamnyam.Constant;
import com.aramirezochoa.nyamnyam.screen.game.room.CollisionWorld;
import com.aramirezochoa.nyamnyam.screen.game.room.TerrainQueries;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.DirectionType;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Actor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.ActorWorld;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.ContactHandler;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Intent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.IntentComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.PhysicsSystem;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.ReboundSurface;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.Array;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.BUBBLE_BASE_LIFETIME_SECONDS;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.BUBBLE_CHAIN_DELAY_SECONDS;

/** Physical and environmental state for an actor-runtime bubble. */
public final class BubbleComponent implements ContactHandler, ReboundSurface {
    private final BubbleType type;
    private final ActorWorld world;
    private final CollisionWorld terrain;
    private final Rectangle interactionBefore = new Rectangle();
    private final Rectangle interactionNow = new Rectangle();
    private float elapsedLifetime;
    private boolean burstRequested;
    private boolean bursting;
    private Actor burstSource;
    private float burstDamage;
    private float burstElapsed;

    BubbleComponent(BubbleType type, ActorWorld world,
                           CollisionWorld terrain) {
        if (type == null) throw new IllegalArgumentException("Bubble type is required");
        this.type = type;
        this.world = world;
        this.terrain = terrain;
    }

    @Override public void update(float deltaTime, Actor actor) {
        BubbleCapture capture = actor.getComponent(BubbleCapture.class);
        if (burstRequested) {
            burstRequested = false;
            bursting = true;
            actor.getCollision().active = false;
            if (capture != null) capture.resolve(actor, terrain, false, burstSource);
            return;
        }

        float elapsed = Math.max(0, deltaTime);
        if (bursting) {
            float previous = burstElapsed;
            burstElapsed += elapsed;
            if (previous < BUBBLE_CHAIN_DELAY_SECONDS && burstElapsed >= BUBBLE_CHAIN_DELAY_SECONDS) {
                hitOverlappingBubbles(actor);
            }
            if (burstElapsed >= Constant.EXPLODE_TIME) actor.getLifecycle().requestRemoval();
        } else {
            elapsedLifetime += elapsed;
            if (elapsedLifetime >= BUBBLE_BASE_LIFETIME_SECONDS) {
                if (capture != null) capture.resolve(actor, terrain, true, null);
                actor.getLifecycle().requestRemoval();
            }
        }
    }

    public BubbleType getType() { return type; }
    public float getElapsedLifetime() { return elapsedLifetime; }
    @Override public boolean canReboundFrom() { return !burstRequested && !bursting; }

    public boolean isBursting() { return bursting; }
    public float getBurstElapsed() { return burstElapsed; }

    @Override public boolean copyOtherContactBounds(Actor other, Rectangle before, Rectangle now) {
        BubbleInteraction interaction = other.getComponent(BubbleInteraction.class);
        if (interaction == null) return false;
        interaction.copyBounds(other, before, now);
        return true;
    }

    @Override public void onContact(Actor actor, Actor other, boolean otherRebounded) {
        if (burstRequested || bursting || otherRebounded) return;
        BubbleInteraction interaction = other.getComponent(BubbleInteraction.class);
        if (interaction.response() == BubbleInteraction.Response.BURST_ON_CONTACT) {
            requestBurst(actor);
            return;
        }
        interaction.copyBounds(other, interactionBefore, interactionNow);
        if (isVerticalImpact(actor, interactionBefore, interactionNow)) {
            requestBurst(actor);
        } else {
            handleLateralContact(actor, other, interactionNow);
        }
    }

    private void handleLateralContact(Actor bubble, Actor source, Rectangle other) {
        Rectangle body = bubble.getCollision().bounds;
        float overlapX = Math.min(body.x + body.width, other.x + other.width) - Math.max(body.x, other.x);
        float overlapY = Math.min(body.y + body.height, other.y + other.height) - Math.max(body.y, other.y);
        float offset = body.x + body.width / 2 - other.x - other.width / 2;
        if (overlapX <= 0 || overlapY < overlapX || offset == 0) return;

        IntentComponent control = source.getIntentComponent();
        if (control == null) return;
        Intent intent = control.getIntent();
        DirectionType pushDirection = offset > 0 ? DirectionType.RIGHT : DirectionType.LEFT;
        if (intent.facing == pushDirection.flip()) {
            requestBurst(bubble);
            return;
        }

        float speed = source.getMotion().velocity.x;
        if (intent.horizontal * offset > 0 && speed * offset > 0
                && bubble.getComponent(BubbleMotor.class).push(bubble, speed)) {
            requestBurst(bubble);
        }
    }

    private boolean isVerticalImpact(Actor actor, Rectangle otherBefore, Rectangle otherNow) {
        Rectangle before = actor.getPreviousCollisionBounds();
        Rectangle now = actor.getCollision().bounds;
        // A jump can start after a lateral contact has already put both boxes in overlap.
        float rise = otherNow.y - otherBefore.y;
        boolean jumpsFromOverlap = otherBefore.overlaps(before)
                && otherBefore.y + otherBefore.height / 2 < before.y + before.height / 2
                && rise > 0 && rise > now.y - before.y;
        if (jumpsFromOverlap) return true;
        return PhysicsSystem.topCrossing(otherBefore, otherNow, before, now) < Float.POSITIVE_INFINITY
                || PhysicsSystem.topCrossing(before, now, otherBefore, otherNow) < Float.POSITIVE_INFINITY;
    }

    /** Starts the normal burst sequence, including any contents and chain reaction. */
    public void requestBurst(Actor actor) {
        requestBurst(actor, null, 0);
    }

    public boolean requestBurst(Actor actor, Actor source, float damage) {
        if (!Float.isFinite(damage) || damage < 0f || bursting || !actor.getLifecycle().isActive()) return false;
        if (burstRequested && damage <= burstDamage) return false;
        burstRequested = true;
        burstSource = source;
        burstDamage = damage;
        return true;
    }

    private void hitOverlappingBubbles(Actor actor) {
        Rectangle blast = actor.getCollision().bounds;
        float x = blast.x + blast.width / 2, y = blast.y + blast.height / 2;
        Array<Actor> actors = world.getActors();
        for (int i = 0; i < actors.size; i++) {
            Actor target = actors.get(i);
            if (!target.getLifecycle().isActive() || !target.getCollision().active) continue;
            BubbleComponent bubble = target.getComponent(BubbleComponent.class);
            Rectangle bounds = target.getCollision().bounds;
            if (bubble != null && blast.overlaps(bounds)
                    && TerrainQueries.isSegmentClear(terrain, x, y, bounds.x + bounds.width / 2, bounds.y + bounds.height / 2)) {
                bubble.requestBurst(target, burstSource, burstDamage);
            }
        }
    }

}
