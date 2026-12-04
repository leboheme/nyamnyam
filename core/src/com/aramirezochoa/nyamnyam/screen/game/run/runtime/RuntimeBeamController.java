package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.aramirezochoa.nyamnyam.Constant;
import com.aramirezochoa.nyamnyam.media.MediaManager;
import com.aramirezochoa.nyamnyam.screen.game.run.BubbleTerrain;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorController;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.*;

/** One Beam's flight, impact and conversion into a physical empty bubble. */
public final class RuntimeBeamController implements ActorController<RuntimeActor> {
    private final RuntimeWorld world;
    private final BubbleTerrain terrain;
    private final RuntimePortalSystem portals;
    private final TextureAtlas atlas;
    private final MediaManager media;
    private final int direction;
    private final RuntimeBeamRenderer renderer;
    private final Vector2 bubblePosition = new Vector2();
    private final Vector2 travelVelocity = new Vector2();
    private RuntimeActor actor;
    private RuntimeProjectileComponent projectile;
    private float pendingTime;
    private boolean pending;
    private boolean blocked;
    private boolean exploding;
    private float explosionTime;

    public RuntimeBeamController(RuntimeWorld world, BubbleTerrain terrain,
                                 RuntimePortalSystem portals, TextureAtlas atlas,
                                 MediaManager media, int direction, RuntimeBeamRenderer renderer) {
        this.world = world;
        this.terrain = terrain;
        this.portals = portals;
        this.atlas = atlas;
        this.media = media;
        this.direction = direction;
        this.renderer = renderer;
    }

    @Override public void init(RuntimeActor actor) {
        this.actor = actor;
        projectile = actor.getComponent(RuntimeProjectileComponent.class);
        travelVelocity.set(direction * Constant.BEAM_VELOCITY, 0);
        if (!terrain.canOccupy(actor.getTransform().position.x, actor.getTransform().position.y,
                actor.getTransform().size.x, actor.getTransform().size.y)) explode();
    }

    @Override public void update(float deltaTime) {
        renderer.update(deltaTime);
        if (exploding) {
            explosionTime += deltaTime;
            if (explosionTime >= Constant.EXPLODE_TIME) world.remove(actor);
            return;
        }
        if (pending) {
            pendingTime += deltaTime;
            if (pendingTime >= BEAM_TO_BUBBLE_DELAY_SECONDS) transform();
            return;
        }

        float dx = travelVelocity.x * deltaTime;
        float dy = travelVelocity.y * deltaTime;
        // The portal needs the entering velocity to rotate it on exit. The Beam owns
        // its displacement; zeroing shared velocity avoids a second physics move.
        actor.getMotion().velocity.set(travelVelocity);
        boolean movedByPortal = portals.tryMove(actor, dx, dy);
        if (movedByPortal) travelVelocity.set(actor.getMotion().velocity);
        actor.getMotion().velocity.setZero();
        if (movedByPortal) {
            projectile.advance((float) Math.hypot(dx, dy), deltaTime);
            if (!portals.isInTransit(actor) && hitCreature()) return;
            if (travelVelocity.isZero() || projectile.getTravelledDistance() >= maxDistance())
                startTransform(false);
            return;
        }

        int steps = Math.max(1, (int) Math.ceil(Math.max(Math.abs(dx), Math.abs(dy)) / 4f));
        float stepX = dx / steps, stepY = dy / steps;
        for (int i = 0; i < steps; i++) {
            if (hitCreature()) return;
            Rectangle bounds = actor.getCollision().bounds;
            float edgeX = bounds.x, edgeY = bounds.y;
            float edgeWidth = bounds.width, edgeHeight = bounds.height;
            if (Math.abs(stepX) >= Math.abs(stepY)) {
                edgeWidth = 1;
                if (stepX > 0) edgeX += bounds.width - 1;
            } else {
                edgeHeight = 1;
                if (stepY > 0) edgeY += bounds.height - 1;
            }
            if (!terrain.canTravel(edgeX, edgeY, edgeWidth, edgeHeight, stepX, stepY)) {
                startTransform(true);
                return;
            }
            actor.getTransform().position.add(stepX, stepY);
            actor.syncCollisionBounds();
            projectile.advance((float) Math.hypot(stepX, stepY), deltaTime / steps);
            if (hitCreature()) return;
            if (projectile.getTravelledDistance() >= maxDistance()) {
                startTransform(false);
                return;
            }
        }
    }

    private float maxDistance() {
        return (BASE_ATTACK_RANGE_TILES + NYAM_ATTACK_RANGE_BONUS_TILES) * Constant.TILE_SIZE;
    }

    private boolean hitCreature() {
        if (portals.isInTransit(actor)) return false;
        Rectangle beam = actor.getCollision().bounds;
        for (RuntimeActor target : world.getActors()) {
            RuntimeCombatComponent combat = target.getComponent(RuntimeCombatComponent.class);
            if (combat != null && target.getLifecycle().isActive() && target.getCollision().active
                    && !portals.isInTransit(target)
                    && beam.overlaps(target.getCollision().bounds)
                    && combat.receiveBubbleHit(actor)) {
                media.playSound(MediaManager.SOUND_HIT_PROJECTILE);
                explode();
                return true;
            }
        }
        return false;
    }

    private void startTransform(boolean blocked) {
        pending = true;
        this.blocked = blocked;
        actor.getMotion().velocity.setZero();
        actor.getCollision().active = false;
        renderer.hide();
    }

    private void transform() {
        float width = Constant.CANDY_DIMENSION.x, height = Constant.CANDY_DIMENSION.y;
        float x = actor.getTransform().position.x + (actor.getTransform().size.x - width) / 2f;
        float y = actor.getTransform().position.y + (actor.getTransform().size.y - height) / 2f;
        boolean fits = terrain.findFreePosition(x, y, width, height,
                BUBBLE_SPAWN_ADJUSTMENT, BUBBLE_SPAWN_ADJUSTMENT, bubblePosition);
        RuntimeActor bubble = RuntimeBubbleFactory.bubble(fits ? bubblePosition.x : x,
                fits ? bubblePosition.y : y, RuntimeBubbleContent.EMPTY, atlas, world, terrain, portals);
        bubble.getComponent(RuntimeBubbleMotor.class).getImpulse().set(actor.getMotion().inertia);
        RuntimeActor source = projectile.getSource();
        if (!fits || blocked && source != null && world.getActors().contains(source, true)
                && bubble.getCollision().bounds.overlaps(source.getCollision().bounds)) {
            bubble.getComponent(RuntimeBubbleComponent.class).requestBurst(bubble);
        }
        world.add(bubble);
        world.remove(actor);
    }

    private void explode() {
        exploding = true;
        actor.getMotion().velocity.setZero();
        actor.getCollision().active = false;
        renderer.explode();
    }
}
