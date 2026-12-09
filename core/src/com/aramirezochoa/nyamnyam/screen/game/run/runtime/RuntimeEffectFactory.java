package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.aramirezochoa.nyamnyam.Constant;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.DirectionType;
import com.aramirezochoa.nyamnyam.screen.game.run.creatures.CreatureType;
import com.aramirezochoa.nyamnyam.screen.game.run.creatures.RuntimeCreatureComponent;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Rectangle;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.*;

/** Composes environmental effects, explosions and defeat visuals. */
public final class RuntimeEffectFactory {
    private RuntimeEffectFactory() { }

    public static RuntimeActor spikes(float x, float y) {
        return effect(RuntimeEffectComponent.Type.SPIKES, x, y,
                Constant.SPIKE_DIMENSION.x, Constant.SPIKE_DIMENSION.y);
    }

    public static RuntimeActor tornado(float x, float y) {
        return effect(RuntimeEffectComponent.Type.TORNADO, x, y,
                Constant.TORNADO_DIMENSION.x, Constant.TORNADO_DIMENSION.y);
    }

    /** Spawns one blast and resolves it immediately, while its source is still active. */
    public static void detonate(RuntimeActor source, float radius, int damageHalves, float duration) {
        Rectangle bounds = source.getCollision().bounds;
        float x = bounds.x + bounds.width / 2;
        float y = bounds.y + bounds.height / 2;
        RuntimeActor actor = new RuntimeActor();
        actor.getTransform().set(x - radius, y - radius, radius * 2, radius * 2);
        actor.getCollision().active = false;
        actor.addComponent(new RuntimeExplosion(duration));
        actor.setRenderer(new RuntimeExplosionRenderer());
        RuntimeExecutionContext.currentWorld().add(actor);
        RuntimeExecutionContext.currentCombat().resolveExplosion(source, x, y, radius, damageHalves);
    }

    /** Copies presentation and geometry into a visual actor that only collides with terrain. */
    public static void addDefeatedBody(RuntimeWorld world, RuntimeActor defeated, RuntimeActor player, TextureAtlas atlas) {
        RuntimeCreatureComponent creature = defeated.getComponent(RuntimeCreatureComponent.class);
        if (creature == null) return;

        String species = creature.getType() == CreatureType.DUMMY ? "WALKER" : creature.getType().name();
        TextureRegion airborne = atlas.findRegion(species + "_STAND");
        if (airborne == null) return;
        TextureRegion dead = atlas.findRegion(species + "_DEAD");
        RuntimeIntentComponent control = defeated.getIntentComponent();
        boolean facingLeft = control != null && control.getIntent().facing == DirectionType.LEFT;
        RuntimeTransform source = defeated.getTransform();
        float direction = player == null || source.position.x >= player.getTransform().position.x ? 1 : -1;
        float speed = direction * DEFEAT_BODY_HORIZONTAL_SPEED;
        RuntimeActor actor = new RuntimeActor();
        actor.getTransform().set(source.position.x, source.position.y, source.size.x, source.size.y);
        actor.getCollision().terrainOnly = true;
        actor.getMotion().acceleration.y = -DEFEAT_BODY_GRAVITY;
        actor.getMotion().inheritVelocity(speed, DEFEAT_BODY_UPWARD_SPEED);
        actor.setRenderer(actor.addComponent(new RuntimeDefeatedBody(airborne, dead, facingLeft, speed)));
        actor.syncCollisionBounds();
        world.add(actor);
    }

    private static RuntimeActor effect(RuntimeEffectComponent.Type type, float x, float y,
                                       float width, float height) {
        RuntimeActor actor = new RuntimeActor();
        actor.getTransform().set(x, y, width, height);
        actor.getCollision().layer = CollisionLayer.BOMB;
        actor.addComponent(new RuntimeEffectComponent(type));
        actor.syncCollisionBounds();
        return actor;
    }
}
