package com.aramirezochoa.nyamnyam.screen.game.run.runtime.projectile;

import com.aramirezochoa.nyamnyam.Constant;
import com.aramirezochoa.nyamnyam.media.MediaManager;
import com.aramirezochoa.nyamnyam.screen.game.room.CollisionWorld;
import com.aramirezochoa.nyamnyam.screen.game.room.TerrainCollisionProfile;
import com.aramirezochoa.nyamnyam.screen.game.room.TerrainQueries;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorController;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.ShotDirection;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Actor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.ActorWorld;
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
    private final CollisionWorld terrain;
    private final TextureAtlas atlas;
    private final MediaManager media;
    private final ShotDirection direction;
    private final float range;
    private final float speed;
    private final BeamRenderer renderer;
    private final Vector2 bubblePosition = new Vector2();
    private Actor actor;
    private float pendingTime;
    private boolean pending;
    private boolean exploding;
    private float explosionTime;

    public BeamController(ActorWorld world, CollisionWorld terrain,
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
        ProjectileComponent projectile = actor.getComponent(ProjectileComponent.class);
        projectile.launch(actor, direction.x * speed, direction.y * speed, range,
                Float.POSITIVE_INFINITY, 1, this::onFlightEnd);
        CollisionWorld flight = actor.getCollision().terrainProfile.view(terrain);
        Rectangle body = actor.getCollision().bounds;
        if (!TerrainQueries.isAreaClear(flight, body.x, body.y, body.width, body.height)) {
            projectile.finish(actor, ProjectileComponent.FlightEnd.INVALID_ORIGIN);
        }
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
        }
    }

    private void onFlightEnd(ProjectileComponent.FlightEnd reason) {
        if (reason == ProjectileComponent.FlightEnd.TARGET) {
            media.playSound(MediaManager.SOUND_HIT_PROJECTILE);
        }
        if (reason == ProjectileComponent.FlightEnd.TARGET || reason == ProjectileComponent.FlightEnd.INVALID_ORIGIN) {
            explode();
        } else {
            pending = true;
            renderer.hide();
        }
    }

    private void transform() {
        float width = Constant.BUBBLE_DIMENSION.x, height = Constant.BUBBLE_DIMENSION.y;
        float x = actor.getTransform().position.x + (actor.getTransform().size.x - width) / 2f;
        float y = actor.getTransform().position.y + (actor.getTransform().size.y - height) / 2f;
        CollisionWorld clearance = TerrainCollisionProfile.SOLID_ONLY.view(terrain);
        boolean fits = TerrainQueries.findFreePosition(clearance, x, y, width, height,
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
        renderer.explode();
    }
}
