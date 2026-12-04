package com.aramirezochoa.nyamnyam.screen.game.run;

import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeActor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeBubbleComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeCombatComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimePlayerComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimePlayerMotor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimePortalSystem;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeWorld;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.Array;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.*;

/** JSON bubble contacts, soft groups and iterative burst propagation. */
public class BubbleContactSystem {
    private final BubbleTerrain terrain;
    private final BubbleAttractionService attraction;
    private final RuntimePortalSystem portals;
    private final Rectangle previousPlayer = new Rectangle();
    private final Rectangle previousBubble = new Rectangle();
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

    public void update(RuntimeWorld world, RuntimeActor player, float deltaTime) {
        for (int i = 0; i < world.getActors().size; i++) {
            RuntimeActor actor = world.getActors().get(i);
            RuntimeBubbleComponent bubble = actor.getComponent(RuntimeBubbleComponent.class);
            if (bubble == null || !actor.getLifecycle().isActive()) continue;
            bubble.relaxPressure(BUBBLE_PRESSURE_RELAXATION_PER_SECOND * deltaTime);
            bubble.advance(deltaTime);
            if (bubble.isBurstFinished()) {
                world.remove(actor);
                continue;
            }
            if (bubble.isBursting()) continue;
            if (bubble.getElapsedLifetime() >= BUBBLE_COLD_SECONDS
                    + BUBBLE_WARM_SECONDS + BUBBLE_HOT_SECONDS) {
                world.remove(actor);
            }
        }

        if (player != null && player.getLifecycle().isActive()
                && player.getCollision().active
                && !portals.isInTransit(player)
                && !player.getComponent(RuntimePlayerComponent.class).isDefeated()) {
            previousPlayer.set(player.getPreviousCollisionBounds());
            RuntimePlayerComponent playerComponent = player.getComponent(RuntimePlayerComponent.class);
            boolean jumpRequested = player.getIntentComponent().getIntent().jump;
            float intendedX = player.getMotion().velocity.x;
            float intendedY = player.getMotion().velocity.y;

            for (int i = 0; i < world.getActors().size; i++) {
                RuntimeActor actor = world.getActors().get(i);
                RuntimeBubbleComponent bubble = actor.getComponent(RuntimeBubbleComponent.class);
                if (bubble == null || !actor.getLifecycle().isActive()
                        || !actor.getCollision().active || bubble.isBurstRequested()) continue;
                Rectangle bubbleBox = actor.getCollision().bounds;
                previousBubble.set(actor.getPreviousCollisionBounds());

                float oldGap = previousPlayer.y - (previousBubble.y + previousBubble.height);
                float newGap = player.getCollision().bounds.y
                        - (bubbleBox.y + bubbleBox.height);
                boolean horizontalOverlap = overlapsHorizontallyAtCrossing(
                        player.getCollision().bounds, bubbleBox, oldGap, newGap);
                if (player.getMotion().velocity.y <= 0 && oldGap >= -BUBBLE_CONTACT_MARGIN
                        && newGap <= 0 && horizontalOverlap) {
                    if (jumpRequested) {
                        movePlayer(player, 0, -newGap);
                        RuntimePlayerMotor motor = player.getComponent(RuntimePlayerMotor.class);
                        if (motor != null) motor.rebound();
                        break;
                    } else {
                        bubble.requestBurst();
                    }
                    continue;
                }
                if (!touches(player.getCollision().bounds, bubbleBox)) continue;

                float oldHeadGap = previousBubble.y - (previousPlayer.y + previousPlayer.height);
                float newHeadGap = bubbleBox.y
                        - (player.getCollision().bounds.y + player.getCollision().bounds.height);
                if (oldHeadGap >= -BUBBLE_CONTACT_MARGIN
                        && newHeadGap <= BUBBLE_CONTACT_MARGIN
                        && player.getCollision().bounds.y < bubbleBox.y) {
                    float risingSpeed = Math.max(0, intendedY);
                    float impactSpeed = risingSpeed - actor.getMotion().velocity.y;
                    if (impactSpeed >= BUBBLE_UNDERSIDE_BURST_IMPACT_SPEED) {
                        bubble.requestBurst();
                        continue;
                    }
                    boolean dense = !canCompress(world, actor, 0, BUBBLE_BLOCKED_PROBE_DISTANCE);
                    boolean blocked = pushBubble(world, actor, 0,
                            Math.max(BUBBLE_MIN_UPWARD_PUSH_SPEED, risingSpeed), 0);
                    if (risingSpeed > 0 || jumpRequested || dense)
                        bubble.press(deltaTime, impactSpeed, blocked);
                    if (!bubble.isBurstRequested()) {
                        movePlayer(player, 0, Math.min(0, newHeadGap));
                        if (player.getMotion().velocity.y > 0) player.getMotion().velocity.y = 0;
                    }
                    continue;
                }

                boolean playerOnLeft = previousPlayer.x + previousPlayer.width / 2
                        < previousBubble.x + previousBubble.width / 2;
                float penetration = playerOnLeft
                        ? player.getCollision().bounds.x + player.getCollision().bounds.width - bubbleBox.x
                        : bubbleBox.x + bubbleBox.width - player.getCollision().bounds.x;
                if (penetration <= 0) continue;
                float outward = playerOnLeft ? 1 : -1;
                float relativeSpeed = outward
                        * (intendedX - actor.getMotion().velocity.x);
                if (outward * intendedX > BUBBLE_CONTACT_MOVEMENT_EPSILON) {
                    boolean blocked = pushBubble(world, actor, 0, 0, outward * penetration);
                    bubble.press(blocked ? deltaTime : 0, relativeSpeed, blocked);
                    if (blocked && !bubble.isBurstRequested()) {
                        float remaining = playerOnLeft
                                ? player.getCollision().bounds.x + player.getCollision().bounds.width - bubbleBox.x
                                : bubbleBox.x + bubbleBox.width - player.getCollision().bounds.x;
                        if (remaining > BUBBLE_CONTACT_MOVEMENT_EPSILON) bubble.requestBurst();
                    }
                } else {
                    movePlayerAsFarAsPossible(player, -outward * penetration);
                    float remaining = playerOnLeft
                            ? player.getCollision().bounds.x + player.getCollision().bounds.width - bubbleBox.x
                            : bubbleBox.x + bubbleBox.width - player.getCollision().bounds.x;
                    if (remaining > BUBBLE_CONTACT_MOVEMENT_EPSILON) {
                        boolean blocked = pushBubble(world, actor, 0, 0, outward * remaining);
                        bubble.press(blocked ? deltaTime : 0, relativeSpeed, blocked);
                    }
                }
            }
        }
        for (int i = 0; i < world.getActors().size; i++) {
            RuntimeActor bubbleActor = world.getActors().get(i);
            RuntimeBubbleComponent bubble = bubbleActor.getComponent(RuntimeBubbleComponent.class);
            if (bubble == null || !bubbleActor.getLifecycle().isActive()
                    || !bubbleActor.getCollision().active || bubble.isBurstRequested()
                    || portals.isInTransit(bubbleActor)) continue;
            for (int j = 0; j < world.getActors().size; j++) {
                RuntimeActor target = world.getActors().get(j);
                RuntimeCombatComponent combat = target.getComponent(RuntimeCombatComponent.class);
                if (combat == null || !target.getLifecycle().isActive()
                        || !target.getCollision().active || portals.isInTransit(target)
                        || !bubbleActor.getCollision().bounds.overlaps(target.getCollision().bounds)) continue;
                if (combat.receiveBubbleHit(bubbleActor)) {
                    bubble.requestBurst();
                    break;
                }
            }
        }
        propagateBursts(world);
    }

    private boolean movePlayer(RuntimeActor player, float dx, float dy) {
        if (!terrain.canTravel(player.getTransform().position.x, player.getTransform().position.y,
                player.getTransform().size.x, player.getTransform().size.y, dx, dy)) return false;
        player.getTransform().position.add(dx, dy);
        player.syncCollisionBounds();
        return true;
    }

    private void movePlayerAsFarAsPossible(RuntimeActor player, float dx) {
        float fraction = travelFraction(player.getTransform().position.x,
                player.getTransform().position.y, player.getTransform().size.x,
                player.getTransform().size.y, dx);
        movePlayer(player, dx * fraction, 0);
    }

    private float travelFraction(float x, float y, float width, float height, float dx) {
        if (terrain.canTravel(x, y, width, height, dx, 0)) return 1;
        float allowed = 0, blocked = 1;
        for (int i = 0; i < 12; i++) {
            float middle = (allowed + blocked) / 2;
            if (terrain.canTravel(x, y, width, height, dx * middle, 0)) allowed = middle;
            else blocked = middle;
        }
        return allowed;
    }

    private boolean pushBubble(RuntimeWorld world, RuntimeActor actor, float x, float y,
                               float displacementX) {
        RuntimeBubbleComponent bubble = actor.getComponent(RuntimeBubbleComponent.class);
        float probeX = Math.signum(displacementX != 0 ? displacementX : x)
                * BUBBLE_BLOCKED_PROBE_DISTANCE;
        float probeY = Math.signum(y) * BUBBLE_BLOCKED_PROBE_DISTANCE;
        boolean blocked = !terrain.canTravel(actor.getTransform().position.x,
                actor.getTransform().position.y, actor.getTransform().size.x,
                actor.getTransform().size.y, probeX, probeY)
                || !canCompress(world, actor, probeX, probeY);
        bubble.push(blocked ? 0 : x, blocked ? 0 : y);
        if (displacementX != 0) {
            float fraction = travelFraction(actor.getTransform().position.x,
                    actor.getTransform().position.y, actor.getTransform().size.x,
                    actor.getTransform().size.y, displacementX);
            if (!canCompress(world, actor, displacementX * fraction, 0)) {
                float allowed = 0, dense = fraction;
                for (int i = 0; i < 12; i++) {
                    float middle = (allowed + dense) / 2;
                    if (canCompress(world, actor, displacementX * middle, 0)) allowed = middle;
                    else dense = middle;
                }
                fraction = allowed;
                blocked = true;
            }
            if (fraction < 1) blocked = true;
            actor.getTransform().position.x += displacementX * fraction;
            actor.syncCollisionBounds();
        }
        return blocked;
    }

    private boolean canCompress(RuntimeWorld world, RuntimeActor bubble, float dx, float dy) {
        float current = density(world, bubble, 0, 0);
        return density(world, bubble, dx, dy) <= Math.max(BUBBLE_CLUSTER_MAX_OVERLAP,
                current + BUBBLE_CONTACT_MOVEMENT_EPSILON);
    }

    private float density(RuntimeWorld world, RuntimeActor bubble, float dx, float dy) {
        Rectangle box = bubble.getCollision().bounds;
        float total = 0;
        for (int i = 0; i < world.getActors().size; i++) {
            RuntimeActor other = world.getActors().get(i);
            RuntimeBubbleComponent otherBubble = other.getComponent(RuntimeBubbleComponent.class);
            if (other == bubble || otherBubble == null || !other.getLifecycle().isActive()
                    || otherBubble.isBurstRequested()) continue;
            float overlapX = Math.min(box.x + dx + box.width, other.getCollision().bounds.x
                    + other.getCollision().bounds.width)
                    - Math.max(box.x + dx, other.getCollision().bounds.x);
            float overlapY = Math.min(box.y + dy + box.height, other.getCollision().bounds.y
                    + other.getCollision().bounds.height)
                    - Math.max(box.y + dy, other.getCollision().bounds.y);
            if (overlapX > 0 && overlapY > 0
                    && terrain.connects(centerX(bubble) + dx, centerY(bubble) + dy,
                    centerX(other), centerY(other))) {
                total += overlapX * overlapY / (box.width * box.height);
            }
        }
        return total;
    }

    private void propagateBursts(RuntimeWorld world) {
        bursts.clear();
        for (int i = 0; i < world.getActors().size; i++) {
            RuntimeActor actor = world.getActors().get(i);
            RuntimeBubbleComponent bubble = actor.getComponent(RuntimeBubbleComponent.class);
            if (bubble != null && actor.getLifecycle().isActive() && actor.getCollision().active
                    && bubble.isBurstRequested()) {
                bursts.add(actor);
            }
        }
        for (int i = 0; i < bursts.size; i++) {
            RuntimeActor bubble = bursts.get(i);
            for (int j = 0; j < world.getActors().size; j++) {
                RuntimeActor candidate = world.getActors().get(j);
                RuntimeBubbleComponent candidateBubble = candidate.getComponent(RuntimeBubbleComponent.class);
                if (candidateBubble != null && candidate.getLifecycle().isActive()
                        && candidate.getCollision().active
                        && !bursts.contains(candidate, true) && connected(bubble, candidate)) {
                    bursts.add(candidate);
                    candidateBubble.requestBurst();
                }
            }
            RuntimeBubbleComponent component = bubble.getComponent(RuntimeBubbleComponent.class);
            component.beginBurst();
            bubble.getCollision().active = false;
        }
        bursts.clear();
    }

    private boolean connected(RuntimeActor first, RuntimeActor second) {
        float dx = centerX(first) - centerX(second);
        float dy = centerY(first) - centerY(second);
        float reach = radius(first) + radius(second) + BUBBLE_CONTACT_MARGIN;
        return dx * dx + dy * dy <= reach * reach
                && terrain.connects(centerX(first), centerY(first), centerX(second), centerY(second));
    }

    private float radius(RuntimeActor actor) {
        return Math.min(actor.getTransform().size.x, actor.getTransform().size.y) / 2;
    }

    private float centerX(RuntimeActor actor) {
        return actor.getTransform().position.x + actor.getTransform().size.x / 2;
    }

    private float centerY(RuntimeActor actor) {
        return actor.getTransform().position.y + actor.getTransform().size.y / 2;
    }

    private boolean touches(Rectangle first, Rectangle second) {
        return first.x <= second.x + second.width + BUBBLE_CONTACT_MARGIN
                && first.x + first.width + BUBBLE_CONTACT_MARGIN >= second.x
                && first.y <= second.y + second.height + BUBBLE_CONTACT_MARGIN
                && first.y + first.height + BUBBLE_CONTACT_MARGIN >= second.y;
    }

    private boolean overlapsHorizontallyAtCrossing(Rectangle player, Rectangle bubble,
                                                   float oldGap, float newGap) {
        float fraction = oldGap == newGap ? 0
                : Math.max(0, Math.min(1, oldGap / (oldGap - newGap)));
        float playerX = previousPlayer.x + (player.x - previousPlayer.x) * fraction;
        float bubbleX = previousBubble.x + (bubble.x - previousBubble.x) * fraction;
        return playerX < bubbleX + bubble.width && playerX + player.width > bubbleX;
    }

}
