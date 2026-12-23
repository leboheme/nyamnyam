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
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.Array;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.*;

/** A horizontal hostile energy shot. It moves in bounded steps and ends at terrain or a player hit. */
public final class EnergyProjectile implements ActorComponent, Renderer {
    private final BubbleTerrain terrain;
    private final DirectionType direction;
    private final Array<TextureAtlas.AtlasRegion> frames;
    private final AttackComponent attack;
    private final ProjectileComponent projectile;

    private EnergyProjectile(Actor actor, BubbleTerrain terrain, DirectionType direction, TextureAtlas atlas) {
        this.terrain = terrain;
        this.direction = direction;
        frames = atlas == null ? null : atlas.findRegions("ENERGY");
        if (frames != null && frames.isEmpty()) throw new IllegalStateException("Missing energy projectile frames");
        projectile = actor.getComponent(ProjectileComponent.class);
        attack = actor.addComponent(new AttackComponent());
        attack.activate(CombatShape.body(), direction, target -> target.getComponent(PlayerComponent.class) != null,
                1, BASIC_ENEMY_DAMAGE_HALVES);
    }

    public static void spawn(Actor shooter, ActorWorld world, BubbleTerrain terrain, TextureAtlas atlas) {
        Rectangle body = shooter.getCollision().bounds;
        DirectionType direction = shooter.getIntentComponent().getIntent().facing;
        float x = body.x + (body.width - FOLL_SHOT_SIZE) / 2
                + (direction == DirectionType.RIGHT ? FOLL_SHOT_FORWARD_OFFSET : -FOLL_SHOT_FORWARD_OFFSET);
        float y = body.y + (body.height - FOLL_SHOT_SIZE) / 2;
        if (!terrain.canOccupy(x, y, FOLL_SHOT_SIZE, FOLL_SHOT_SIZE)) return;
        Actor actor = ProjectileFactory.projectile(ProjectileType.ENERGY, x, y,
                FOLL_SHOT_SIZE, FOLL_SHOT_SIZE, false, shooter);
        actor.getCollision().layer = CollisionLayer.NONE;
        EnergyProjectile component = actor.addComponent(new EnergyProjectile(actor, terrain, direction, atlas));
        if (atlas != null) actor.setRenderer(component);
        world.add(actor);
    }

    @Override public void update(float dt, Actor actor) {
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
                actor.getLifecycle().requestRemoval();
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
        actor.getLifecycle().requestRemoval();
        return true;
    }

    @Override public void render(Actor actor, SpriteBatch batch) {
        Rectangle bounds = actor.getCollision().bounds;
        int frame = (int) (projectile.getElapsedLifetime() / 0.1f) % frames.size;
        batch.draw(frames.get(frame), bounds.x, bounds.y, bounds.width, bounds.height);
    }
}
