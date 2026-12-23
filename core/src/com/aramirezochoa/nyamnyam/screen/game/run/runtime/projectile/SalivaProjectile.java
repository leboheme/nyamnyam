package com.aramirezochoa.nyamnyam.screen.game.run.runtime.projectile;

import com.aramirezochoa.nyamnyam.screen.game.run.BubbleTerrain;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.DirectionType;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Actor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.ActorComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.ActorWorld;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.AttackComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.CollisionLayer;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.CombatShape;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Renderer;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RoomSimulationContext;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.player.PlayerComponent;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.Array;

import static com.aramirezochoa.nyamnyam.Constant.WORLD_PIXELS_PER_METER;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.*;

/** Foll’s hostile saliva shot, with a short splash at the end of its flight. */
public final class SalivaProjectile implements ActorComponent, Renderer {
    private final BubbleTerrain terrain;
    private final DirectionType direction;
    private final Array<TextureAtlas.AtlasRegion> flightFrames;
    private final Array<TextureAtlas.AtlasRegion> impactFrames;
    private float impactElapsed = -1;
    private final AttackComponent attack;
    private final ProjectileComponent projectile;

    private SalivaProjectile(Actor actor, BubbleTerrain terrain, DirectionType direction, TextureAtlas atlas) {
        this.terrain = terrain;
        this.direction = direction;
        flightFrames = atlas == null ? null : atlas.findRegions("PROJECTILE_SALIVA_FLIGHT");
        impactFrames = atlas == null ? null : atlas.findRegions("PROJECTILE_SALIVA_IMPACT");
        if (atlas != null && (flightFrames.isEmpty() || impactFrames.isEmpty())) {
            throw new IllegalStateException("Missing saliva projectile frames");
        }
        projectile = actor.getComponent(ProjectileComponent.class);
        attack = actor.addComponent(new AttackComponent());
        attack.activate(CombatShape.body(), direction, target -> target.getComponent(PlayerComponent.class) != null,
                1, BASIC_ENEMY_DAMAGE_HALVES);
    }

    public static void spawn(Actor shooter, ActorWorld world, BubbleTerrain terrain, TextureAtlas atlas) {
        Rectangle body = shooter.getCollision().bounds;
        DirectionType direction = shooter.getIntentComponent().getIntent().facing;
        float x = body.x + (body.width - FOLL_SHOT_WIDTH) / 2
                + (direction == DirectionType.RIGHT ? FOLL_SHOT_FORWARD_OFFSET : -FOLL_SHOT_FORWARD_OFFSET);
        float y = body.y + (body.height - FOLL_SHOT_HEIGHT) / 2;
        if (!terrain.canOccupy(x, y, FOLL_SHOT_WIDTH, FOLL_SHOT_HEIGHT)) return;
        Actor actor = ProjectileFactory.projectile(ProjectileType.SALIVA, x, y,
                FOLL_SHOT_WIDTH, FOLL_SHOT_HEIGHT, false, shooter);
        actor.getCollision().layer = CollisionLayer.NONE;
        SalivaProjectile component = actor.addComponent(new SalivaProjectile(actor, terrain, direction, atlas));
        if (atlas != null) actor.setRenderer(component);
        world.add(actor);
    }

    @Override public void update(float dt, Actor actor) {
        if (impactElapsed >= 0) {
            impactElapsed += dt;
            if (impactElapsed >= SALIVA_IMPACT_SECONDS) actor.getLifecycle().requestRemoval();
            return;
        }
        float remaining = FOLL_SHOT_LIFETIME_SECONDS - projectile.getElapsedLifetime();
        if (remaining <= 0) {
            actor.getLifecycle().requestRemoval();
            return;
        }
        float duration = Math.min(dt, remaining);
        float dx = (direction == DirectionType.RIGHT ? 1 : -1) * FOLL_SHOT_SPEED * duration;
        int steps = Math.max(1, (int) Math.ceil(Math.abs(dx) / ROOM_PHYSICS_MAX_MOVEMENT_STEP));
        float step = dx / steps;
        for (int i = 0; i < steps; i++) {
            if (hitPlayer(actor)) return;
            Rectangle bounds = actor.getCollision().bounds;
            if (!terrain.canTravel(bounds.x, bounds.y, bounds.width, bounds.height, step, 0)) {
                startImpact(actor);
                return;
            }
            actor.getTransform().position.x += step;
            actor.syncCollisionBounds();
            projectile.advance(Math.abs(step), duration / steps);
            if (hitPlayer(actor)) return;
        }
    }

    private boolean hitPlayer(Actor actor) {
        RoomSimulationContext.currentCombat().resolveAttack(actor, attack);
        if (attack.contactCount() == 0) return false;
        startImpact(actor);
        return true;
    }

    private void startImpact(Actor actor) {
        impactElapsed = 0;
        attack.close();
        actor.getCollision().active = false;
    }

    @Override public void render(Actor actor, SpriteBatch batch) {
        Rectangle bounds = actor.getCollision().bounds;
        Array<TextureAtlas.AtlasRegion> frames = impactElapsed >= 0 ? impactFrames : flightFrames;
        int frame = impactElapsed >= 0
                ? Math.min(frames.size - 1, (int) (impactElapsed / SALIVA_IMPACT_SECONDS * frames.size))
                : (int) (projectile.getElapsedLifetime() / 0.1f) % frames.size;
        TextureRegion region = frames.get(frame);
        float width = region.getRegionWidth() / (float) WORLD_PIXELS_PER_METER;
        float height = region.getRegionHeight() / (float) WORLD_PIXELS_PER_METER;
        float x = bounds.x + (bounds.width - width) / 2;
        float y = bounds.y + (bounds.height - height) / 2;
        boolean right = direction == DirectionType.RIGHT;
        batch.draw(region, right ? x : x + width, y, right ? width : -width, height);
    }
}
