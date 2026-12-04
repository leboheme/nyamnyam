package com.aramirezochoa.nyamnyam.screen.game.run;

import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeActor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeBubbleComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimePortalSystem;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeWorld;
import com.badlogic.gdx.utils.Array;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.*;

/** Coordinates bubble steering and burst propagation. */
public class BubbleContactSystem {
    private final BubbleAttractionService attraction;
    private final RuntimePortalSystem portals;
    private final BubbleTerrain terrain;
    private final Array<RuntimeActor> bursts = new Array<RuntimeActor>();

    public BubbleContactSystem(BubbleTerrain terrain, BubbleAttractionService attraction,
                               RuntimePortalSystem portals) {
        this.terrain = terrain;
        this.attraction = attraction;
        this.portals = portals;
    }

    public void prepareMotion(RuntimeWorld world, float deltaTime) {
        for (int i = 0; i < world.getActors().size; i++) {
            RuntimeActor actor = world.getActors().get(i);
            RuntimeBubbleComponent bubble = actor.getComponent(RuntimeBubbleComponent.class);
            if (bubble == null || !actor.getLifecycle().isActive() || bubble.isBursting()) continue;
            bubble.getSteering().setZero();
            attraction.setVelocity(actor.getId(), centerX(actor), centerY(actor), bubble.getSteering());
            bubble.getSteering().add(bubble.getImpulse()).limit(BUBBLE_MAX_PUSH_SPEED);
            actor.getMotion().velocity.set(bubble.getSteering());
            bubble.dampImpulse(deltaTime);
        }
    }

    public void update(RuntimeWorld world) {
        propagateBursts(world);
    }

    private void propagateBursts(RuntimeWorld world) {
        bursts.clear();
        for (int i = 0; i < world.getActors().size; i++) {
            RuntimeActor actor = world.getActors().get(i);
            RuntimeBubbleComponent bubble = actor.getComponent(RuntimeBubbleComponent.class);
            if (bubble != null && actor.getLifecycle().isActive() && actor.getCollision().active
                    && bubble.isBurstRequested()) bursts.add(actor);
        }
        for (int i = 0; i < bursts.size; i++) {
            RuntimeActor bubble = bursts.get(i);
            for (int j = 0; j < world.getActors().size; j++) {
                RuntimeActor candidate = world.getActors().get(j);
                RuntimeBubbleComponent candidateBubble = candidate.getComponent(RuntimeBubbleComponent.class);
                if (candidateBubble != null && candidate.getLifecycle().isActive()
                        && candidate.getCollision().active
                        && !portals.isInTransit(candidate)
                        && !bursts.contains(candidate, true) && connected(bubble, candidate)) {
                    bursts.add(candidate);
                    candidateBubble.requestBurst(candidate);
                }
            }
            RuntimeBubbleComponent component = bubble.getComponent(RuntimeBubbleComponent.class);
            component.beginBurst();
            bubble.getCollision().active = false;
        }
        bursts.clear();
    }

    private boolean connected(RuntimeActor first, RuntimeActor second) {
        return first.getCollision().bounds.overlaps(second.getCollision().bounds)
                && terrain.connects(centerX(first), centerY(first), centerX(second), centerY(second));
    }

    private float centerX(RuntimeActor actor) {
        return actor.getTransform().position.x + actor.getTransform().size.x / 2;
    }

    private float centerY(RuntimeActor actor) {
        return actor.getTransform().position.y + actor.getTransform().size.y / 2;
    }
}
