package com.aramirezochoa.nyamnyam.screen.game.run.runtime.projectile;

import com.aramirezochoa.nyamnyam.Constant;
import com.aramirezochoa.nyamnyam.media.MediaManager;
import com.aramirezochoa.nyamnyam.screen.game.room.TerrainCollisionProfile;
import com.aramirezochoa.nyamnyam.screen.game.run.BubbleTerrain;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorController;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.DirectionType;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.ShotDirection;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Actor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.ActorWorld;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.AttackComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RoomSimulationContext;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.bubble.BubbleComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.bubble.BubbleFactory;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.bubble.BubbleMotor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.bubble.BubbleType;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.*;

/** One Beam's flight, impact and conversion into a physical empty bubble. */
public final class BeamController implements ActorController<Actor> {
    private final ActorWorld world;
    private final BubbleTerrain terrain;
    private final TextureAtlas atlas;
    private final MediaManager media;
    private final ShotDirection direction;
    private final float range;
    private final float speed;
    private final BeamRenderer renderer;
    private final Vector2 bubblePosition = new Vector2();
    private Actor actor;
    private ProjectileComponent projectile;
    private AttackComponent contact;
    private float pendingTime;
    private boolean pending;
    private boolean exploding;
    private float explosionTime;

    public BeamController(ActorWorld world, BubbleTerrain terrain,
                          TextureAtlas atlas, MediaManager media, ShotDirection direction,
                          float range, float speed, BeamRenderer renderer) {
        this.world = world;
        this.terrain = terrain;
        this.atlas = atlas;
        this.media = media;
        this.direction = direction;
        this.range = range;
        this.speed = speed;
        this.renderer = renderer;
    }

    @Override public void init(Actor actor) {
        this.actor = actor;
        projectile = actor.getComponent(ProjectileComponent.class);
        contact = actor.addComponent(new AttackComponent());
        contact.activateProjectile(direction.x < 0 ? DirectionType.LEFT : DirectionType.RIGHT);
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

        float remaining = Math.max(0, range - projectile.getTravelledDistance());
        float distance = Math.min(remaining, speed * deltaTime);
        int steps = Math.max(1, (int) Math.ceil(distance / ROOM_PHYSICS_MAX_MOVEMENT_STEP));
        float stepX = direction.x * distance / steps, stepY = direction.y * distance / steps;
        for (int i = 0; i < steps; i++) {
            if (contactTarget()) return;
            Rectangle bounds = actor.getCollision().bounds;
            float edgeX = stepX > 0 ? bounds.x + bounds.width - BEAM_TERRAIN_PROBE_WIDTH : bounds.x;
            boolean clear = stepY == 0
                    ? terrain.canTravel(edgeX, bounds.y, BEAM_TERRAIN_PROBE_WIDTH, bounds.height, stepX, 0)
                    : terrain.canTravel(bounds.x, bounds.y, bounds.width, bounds.height, stepX, stepY);
            if (!clear) {
                startTransform();
                return;
            }
            actor.getTransform().position.add(stepX, stepY);
            actor.syncCollisionBounds();
            projectile.advance(distance / steps, deltaTime / steps);
            if (contactTarget()) return;
            if (projectile.getTravelledDistance() >= range - 0.0001f) {
                startTransform();
                return;
            }
        }
    }

    private boolean contactTarget() {
        RoomSimulationContext.currentCombat().resolveAttack(actor, contact);
        if (contact.contactCount() == 0) return false;
        media.playSound(MediaManager.SOUND_HIT_PROJECTILE);
        explode();
        return true;
    }

    private void startTransform() {
        pending = true;
        contact.close();
        actor.getMotion().velocity.setZero();
        actor.getCollision().active = false;
        renderer.hide();
    }

    private void transform() {
        float width = Constant.BUBBLE_DIMENSION.x, height = Constant.BUBBLE_DIMENSION.y;
        float x = actor.getTransform().position.x + (actor.getTransform().size.x - width) / 2f;
        float y = actor.getTransform().position.y + (actor.getTransform().size.y - height) / 2f;
        BubbleTerrain clearance = terrain.withProfile(TerrainCollisionProfile.FULL_CELL);
        boolean fits = clearance.findFreePosition(x, y, width, height,
                BUBBLE_SPAWN_ADJUSTMENT, BUBBLE_SPAWN_ADJUSTMENT, bubblePosition);
        Actor bubble = BubbleFactory.bubble(fits ? bubblePosition.x : x,
                fits ? bubblePosition.y : y, BubbleType.NORMAL, atlas, world, terrain);
        bubble.getComponent(BubbleMotor.class).getImpulse().set(actor.getMotion().inertia);
        if (!fits) {
            bubble.getComponent(BubbleComponent.class).requestBurst(bubble);
        }
        world.add(bubble);
        world.remove(actor);
    }

    private void explode() {
        exploding = true;
        contact.close();
        actor.getMotion().velocity.setZero();
        actor.getCollision().active = false;
        renderer.explode();
    }
}
