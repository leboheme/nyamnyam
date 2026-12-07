package com.aramirezochoa.nyamnyam.screen.game.run.creatures;

import com.aramirezochoa.nyamnyam.screen.game.room.CollisionWorld;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.DirectionType;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.VisionField;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.CollisionLayer;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeActor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeAngerComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeAttackComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeCombatComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeHurtboxes;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeIntentComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeResistanceComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeWearReceiver;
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
        actor.addComponent(new RuntimeWearReceiver(atlas, type != CreatureType.WALKER_X));
        RuntimeCombatComponent combat = actor.addComponent(new RuntimeCombatComponent(type != CreatureType.DUMMY));
        RuntimeAngerComponent anger = actor.addComponent(new RuntimeAngerComponent());
        switch (type) {
            case DUMMY -> {
                float tile = terrain.getTileSize();
                actor.addComponent(new RuntimeHurtboxes(new Rectangle(0, tile / 4, tile, tile),
                        new Rectangle(0, 7 * tile / 4, tile, tile)));
                actor.addComponent(new RuntimeFSMCreatureController(actor, CreatureAction.PATROL, null, null,
                        new RuntimeDummyPatrol(terrain, facing)));
                if (atlas != null) {
                    RuntimeSpriteRenderer sprite = new RuntimeSpriteRenderer(atlas.findRegion("WALKER_STAND"));
                    setDamageRenderer(actor, combat, anger, (dummy, batch) -> {
                        float previousColor = batch.getPackedColor();
                        if (!anger.isAngry() && !combat.isStunned()) batch.setColor(0.9f, 0.6f, 0.35f, 1f);
                        sprite.render(dummy, batch);
                        batch.setPackedColor(previousColor);
                    });
                }
            }
            case WALKER, WALKER_B, WALKER_X, HOPPER -> {
                actor.addComponent(RuntimeHurtboxes.body());
                actor.getIntentComponent().getIntent().facing = facing;
                CreatureBrain brain = switch (type) {
                    case WALKER -> new WalkerBrain();
                    case WALKER_B -> {
                        actor.addComponent(new RuntimeAttackComponent());
                        yield new WalkerBBrain();
                    }
                    case WALKER_X -> new WalkerXBrain();
                    case HOPPER -> {
                        actor.addComponent(new RuntimeAttackComponent());
                        addVision(actor, terrain, facing, HOPPER_VISION_RANGE_TILES,
                                HOPPER_VISION_HALF_ANGLE_DEGREES, HOPPER_VISIBLE_SAMPLES);
                        yield new HopperBrain();
                    }
                    default -> throw new IllegalStateException("Expected a Walker variant or Hopper");
                };
                actor.addComponent(new RuntimeFSMCreatureController(actor, CreatureAction.PATROL, null, null, brain));
                if (atlas != null) {
                    String region = type == CreatureType.HOPPER ? "HOPPER_STAND" : "WALKER_STAND";
                    setDamageRenderer(actor, combat, anger, new RuntimeWalkerRenderer(atlas.findRegion(region), type));
                }
            }
            case BIG_WALKER -> {
                actor.addComponent(RuntimeHurtboxes.body());
                actor.addComponent(new RuntimeAttackComponent());
                RuntimeBigWalkerController controller = new RuntimeBigWalkerController(facing);
                actor.addComponent(new RuntimeFSMCreatureController(actor, CreatureAction.PATROL, CreatureAction.STAMPEDE, CreatureAction.REST, controller));
                if (atlas != null) {
                    setDamageRenderer(actor, combat, anger, new RuntimeBigWalkerRenderer(
                            atlas.findRegion("BIG_WALKER_STAND")));
                }
            }
            case TURNER -> {
                actor.addComponent(RuntimeHurtboxes.body());
                actor.addComponent(new RuntimeAttackComponent());
                addVision(actor, terrain, facing, TURNER_VISION_RANGE_TILES,
                        TURNER_VISION_HALF_ANGLE_DEGREES, TURNER_VISIBLE_SAMPLES);
                RuntimeTurnerController controller = new RuntimeTurnerController(terrain, world, facing);
                actor.addComponent(new RuntimeFSMCreatureController(actor, CreatureAction.TURN_PAUSE, CreatureAction.OBSERVE, null, controller));
                if (atlas != null) setDamageRenderer(actor, combat, anger, new RuntimeTurnerRenderer(atlas.findRegion("TURNER_STAND"), controller));
            }
        }
        actor.syncCollisionBounds();
        return actor;
    }

    private static void setDamageRenderer(RuntimeActor actor, RuntimeCombatComponent combat, RuntimeAngerComponent anger,
                                          RuntimeRenderer renderer) {
        actor.setRenderer((owner, batch) -> {
            float elapsed = combat.getSecondsSinceDamage();
            if (elapsed < CREATURE_HURT_SECONDS && ((int) (elapsed / CREATURE_DAMAGE_BLINK_SECONDS) & 1) == 0) return;
            if (!combat.isStunned() && !anger.isAngry()) {
                renderer.render(owner, batch);
                return;
            }
            float previousColor = batch.getPackedColor();
            if (combat.isStunned()) batch.setColor(0.55f, 0.9f, 1f, 1f);
            else batch.setColor(1f, 0.45f, 0.75f, 1f);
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
