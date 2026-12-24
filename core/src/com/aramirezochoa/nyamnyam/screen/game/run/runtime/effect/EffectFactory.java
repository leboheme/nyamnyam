package com.aramirezochoa.nyamnyam.screen.game.run.runtime.effect;

import com.aramirezochoa.nyamnyam.Constant;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.DirectionType;
import com.aramirezochoa.nyamnyam.screen.game.run.creatures.CreatureComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Actor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.ActorWorld;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.CollisionLayer;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.IntentComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RoomSimulationContext;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Transform;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Rectangle;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.*;

/** Composes environmental effects, explosions and defeat visuals. */
public final class EffectFactory {
    private EffectFactory() { }

    public static Actor spikes(float x, float y) {
        return effect(EffectComponent.Type.SPIKES, x, y,
                Constant.SPIKE_DIMENSION.x, Constant.SPIKE_DIMENSION.y);
    }

    public static Actor tornado(float x, float y) {
        return effect(EffectComponent.Type.TORNADO, x, y,
                Constant.TORNADO_DIMENSION.x, Constant.TORNADO_DIMENSION.y);
    }

    /** Spawns one blast and resolves it immediately, while its source is still active. */
    public static void detonate(Actor source, float radius, int damageHalves, float duration) {
        detonate(source, radius, damageHalves, duration, -1, false);
    }

    public static void detonate(Actor source, float radius, int damageHalves, float duration,
                                float creatureWear, boolean blockedByTerrain) {
        Rectangle bounds = source.getCollision().bounds;
        float x = bounds.x + bounds.width / 2;
        float y = bounds.y + bounds.height / 2;
        addExplosionVisual(x, y, radius, duration);
        RoomSimulationContext.currentCombat().resolveExplosion(source, x, y, radius, damageHalves,
                creatureWear, blockedByTerrain);
    }

    /** Places the explosion animation without applying any combat effects. */
    public static void addExplosionVisual(float x, float y, float radius, float duration) {
        Actor actor = new Actor();
        actor.getTransform().set(x - radius, y - radius, radius * 2, radius * 2);
        actor.getCollision().active = false;
        actor.addComponent(new Explosion(duration));
        actor.setRenderer(new ExplosionRenderer());
        RoomSimulationContext.currentWorld().add(actor);
    }

    /** Copies presentation and geometry into a visual actor that only collides with terrain. */
    public static void addDefeatedBody(ActorWorld world, Actor defeated, Actor player, TextureAtlas atlas) {
        CreatureComponent creature = defeated.getComponent(CreatureComponent.class);
        if (creature == null) return;

        String prefix = "CREATURE_" + creature.getType().name();
        TextureRegion airborne = atlas.findRegion(prefix + "_HURT", 0);
        TextureRegion dead = atlas.findRegion(prefix + "_DEAD", 0);
        if (airborne == null || dead == null) throw new IllegalStateException("Missing defeat poses for " + prefix);
        IntentComponent control = defeated.getIntentComponent();
        boolean facingLeft = control != null && control.getIntent().facing == DirectionType.LEFT;
        Transform source = defeated.getTransform();
        float direction = player == null || source.position.x >= player.getTransform().position.x ? 1 : -1;
        float speed = direction * DEFEAT_BODY_HORIZONTAL_SPEED;
        Actor actor = new Actor();
        actor.getTransform().set(source.position.x, source.position.y, source.size.x, source.size.y);
        actor.getCollision().terrainOnly = true;
        actor.getMotion().acceleration.y = -DEFEAT_BODY_GRAVITY;
        actor.getMotion().inheritVelocity(speed, DEFEAT_BODY_UPWARD_SPEED);
        actor.setRenderer(actor.addComponent(new DefeatedBody(airborne, dead, facingLeft, speed)));
        actor.syncCollisionBounds();
        world.add(actor);
    }

    private static Actor effect(EffectComponent.Type type, float x, float y,
                                       float width, float height) {
        Actor actor = new Actor();
        actor.getTransform().set(x, y, width, height);
        actor.getCollision().layer = CollisionLayer.BOMB;
        actor.addComponent(new EffectComponent(type));
        actor.syncCollisionBounds();
        return actor;
    }
}
