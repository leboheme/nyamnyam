package com.aramirezochoa.nyamnyam.screen.game.run.creatures;

import com.aramirezochoa.nyamnyam.screen.game.room.CollisionWorld;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.DirectionType;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.VisionField;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.CollisionLayer;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeActor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeAttackComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeBubbleCaptureReceiver;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeCombatComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeHurtboxes;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeIntentComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeResistanceComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeSpriteRenderer;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeRenderer;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeVisionDebugComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeWorld;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.math.Rectangle;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.*;

/** Creates composed creature actors. */
public final class RuntimeCreatureFactory {
    private RuntimeCreatureFactory() { }

    public static RuntimeActor create(CreatureType type, float x, float y, int layoutSpawnIndex,
                                      DirectionType facing, CollisionWorld terrain, RuntimeWorld world, TextureAtlas atlas) {
        RuntimeActor actor = new RuntimeActor();
        actor.getTransform().set(x, y, type.getDimension().x, type.getDimension().y);
        actor.getCollision().layer = CollisionLayer.ENEMY;
        actor.getMotion().affectedByGravity = true;
        actor.addComponent(new RuntimeCreatureComponent(type, layoutSpawnIndex));
        actor.addComponent(new RuntimeIntentComponent());
        actor.addComponent(new RuntimeResistanceComponent(type.getResistance()));
        actor.addComponent(new RuntimeBubbleCaptureReceiver(atlas));
        RuntimeCombatComponent health = actor.addComponent(type == CreatureType.DUMMY
                ? RuntimeCombatComponent.infiniteHealth() : new RuntimeCombatComponent(type.getHealthHalves(), 1));
        switch (type) {
            case DUMMY -> {
                float tile = terrain.getTileSize();
                actor.addComponent(new RuntimeHurtboxes(new Rectangle(0, tile / 4, tile, tile),
                        new Rectangle(0, 7 * tile / 4, tile, tile)));
                new RuntimeDummyPatrol(terrain, facing).init(actor);
                if (atlas != null) {
                    RuntimeSpriteRenderer sprite = new RuntimeSpriteRenderer(atlas.findRegion("WALKER_STAND"));
                    setDamageRenderer(actor, health, (dummy, batch) -> {
                        float previousColor = batch.getPackedColor();
                        batch.setColor(0.9f, 0.6f, 0.35f, 1f);
                        sprite.render(dummy, batch);
                        batch.setPackedColor(previousColor);
                    });
                }
            }
            case WALKER -> {
                actor.addComponent(RuntimeHurtboxes.body());
                addVision(actor, terrain, facing, WALKER_VISION_RANGE_TILES,
                        WALKER_VISION_HALF_ANGLE_DEGREES, WALKER_VISIBLE_SAMPLES);
                RuntimeWalkerController controller = new RuntimeWalkerController(terrain, world, facing);
                controller.init(actor);
                if (atlas != null) setDamageRenderer(actor, health, new RuntimeWalkerRenderer(atlas.findRegion("WALKER_STAND"), controller));
            }
            case BIG_WALKER -> {
                actor.addComponent(RuntimeHurtboxes.body());
                actor.addComponent(new RuntimeAttackComponent());
                RuntimeBigWalkerController controller = new RuntimeBigWalkerController(facing);
                controller.init(actor);
                if (atlas != null) {
                    setDamageRenderer(actor, health, new RuntimeBigWalkerRenderer(
                            atlas.findRegion("BIG_WALKER_STAND"), controller));
                }
            }
            case TURNER -> {
                actor.addComponent(RuntimeHurtboxes.body());
                actor.addComponent(new RuntimeAttackComponent());
                addVision(actor, terrain, facing, TURNER_VISION_RANGE_TILES,
                        TURNER_VISION_HALF_ANGLE_DEGREES, TURNER_VISIBLE_SAMPLES);
                RuntimeTurnerController controller = new RuntimeTurnerController(terrain, world, facing);
                controller.init(actor);
                if (atlas != null) setDamageRenderer(actor, health, new RuntimeTurnerRenderer(atlas.findRegion("TURNER_STAND"), controller));
            }
        }
        actor.syncCollisionBounds();
        return actor;
    }

    private static void setDamageRenderer(RuntimeActor actor, RuntimeCombatComponent health, RuntimeRenderer renderer) {
        actor.setRenderer((owner, batch) -> {
            float elapsed = health.getSecondsSinceDamage();
            if (elapsed < CREATURE_HURT_SECONDS && ((int) (elapsed / CREATURE_DAMAGE_BLINK_SECONDS) & 1) == 0) return;
            if (!health.isStunned()) {
                renderer.render(owner, batch);
                return;
            }
            float previousColor = batch.getPackedColor();
            batch.setColor(0.55f, 0.9f, 1f, 1f);
            renderer.render(owner, batch);
            batch.setPackedColor(previousColor);
        });
    }

    private static void addVision(RuntimeActor actor, CollisionWorld terrain, DirectionType facing,
                                  float rangeTiles, float angle, int samples) {
        actor.addComponent(new RuntimeVisionDebugComponent(
                new VisionField(rangeTiles * terrain.getTileSize(), angle, samples), 0.75f)).setDirection(facing);
    }
}
