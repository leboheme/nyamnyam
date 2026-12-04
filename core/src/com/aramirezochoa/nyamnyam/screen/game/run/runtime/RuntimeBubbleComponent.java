package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.aramirezochoa.nyamnyam.Constant;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomMaterial;
import com.aramirezochoa.nyamnyam.screen.game.run.BubbleTerrain;
import com.aramirezochoa.nyamnyam.screen.game.run.RoomRole;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.Array;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.BUBBLE_CHAIN_DELAY_SECONDS;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.BUBBLE_COLD_SECONDS;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.BUBBLE_HOT_SECONDS;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.BUBBLE_WARM_SECONDS;

/** Physical and environmental state for an actor-runtime bubble. */
public final class RuntimeBubbleComponent implements RuntimeContactHandler {
    private RuntimeBubbleContent content;
    private final RuntimeWorld world;
    private final BubbleTerrain terrain;
    private final RuntimePortalSystem portals;
    private float elapsedLifetime;
    private boolean burstRequested;
    private boolean bursting;
    private float burstElapsed;

    RuntimeBubbleComponent(RuntimeBubbleContent content, RuntimeWorld world,
                           BubbleTerrain terrain, RuntimePortalSystem portals) {
        if (content == null) throw new IllegalArgumentException("Bubble content is required");
        this.content = content;
        this.world = world;
        this.terrain = terrain;
        this.portals = portals;
    }

    @Override public void update(float deltaTime, RuntimeActor actor) {
        if (burstRequested) {
            burstRequested = false;
            bursting = true;
            actor.getCollision().active = false;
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
            if (elapsedLifetime >= BUBBLE_COLD_SECONDS + BUBBLE_WARM_SECONDS + BUBBLE_HOT_SECONDS)
                actor.getLifecycle().requestRemoval();
        }
    }

    public RuntimeBubbleContent getContent() { return content; }
    public void setContent(RuntimeBubbleContent content) {
        if (content == null) throw new IllegalArgumentException("Bubble content is required");
        this.content = content;
    }
    public float getElapsedLifetime() { return elapsedLifetime; }
    public boolean isBursting() { return bursting; }
    public float getBurstElapsed() { return burstElapsed; }

    @Override public void onContact(RuntimeActor actor, RuntimeActor other, boolean otherRebounded) {
        if (burstRequested || bursting) return;
        RuntimeCombatComponent combat = other.getComponent(RuntimeCombatComponent.class);
        boolean player = other.getComponent(RuntimePlayerComponent.class) != null;
        if (!player) {
            RuntimeCreatureComponent creature = other.getComponent(RuntimeCreatureComponent.class);
            if (creature == null || creature.getRoomRole() != RoomRole.ENEMY
                    || combat == null || !combat.isActive() || combat.wasDefeatRequested()) return;
        }
        if (!otherRebounded && !isVerticalImpact(actor, other)) return;
        if (combat != null) combat.receiveBubbleHit(actor);
        requestBurst(actor);
    }

    private boolean isVerticalImpact(RuntimeActor actor, RuntimeActor other) {
        Rectangle before = actor.getPreviousCollisionBounds();
        Rectangle now = actor.getCollision().bounds;
        Rectangle otherBefore = other.getPreviousCollisionBounds();
        Rectangle otherNow = other.getCollision().bounds;
        // A jump can start after a lateral contact has already put both boxes in overlap.
        float rise = otherNow.y - otherBefore.y;
        boolean jumpsFromOverlap = otherBefore.overlaps(before)
                && otherBefore.y + otherBefore.height / 2 < before.y + before.height / 2
                && rise > 0 && rise > now.y - before.y;
        if (jumpsFromOverlap) return true;
        return RuntimePhysicsSystem.topCrossing(otherBefore, otherNow, before, now) < Float.POSITIVE_INFINITY
                || RuntimePhysicsSystem.topCrossing(before, now, otherBefore, otherNow) < Float.POSITIVE_INFINITY;
    }

    void requestBurst(RuntimeActor actor) {
        if (burstRequested || bursting) return;
        burstRequested = true;
        actor.getCollision().material = RoomMaterial.DEFAULT;
    }

    private void hitOverlappingBubbles(RuntimeActor actor) {
        Rectangle blast = actor.getCollision().bounds;
        float x = blast.x + blast.width / 2, y = blast.y + blast.height / 2;
        Array<RuntimeActor> actors = world.getActors();
        for (int i = 0; i < actors.size; i++) {
            RuntimeActor target = actors.get(i);
            if (!target.getLifecycle().isActive() || !target.getCollision().active
                    || portals.isInTransit(target)) continue;
            RuntimeBubbleComponent bubble = target.getComponent(RuntimeBubbleComponent.class);
            Rectangle bounds = target.getCollision().bounds;
            if (bubble != null && blast.overlaps(bounds)
                    && terrain.connects(x, y, bounds.x + bounds.width / 2, bounds.y + bounds.height / 2)) {
                bubble.requestBurst(target);
            }
        }
    }

}
