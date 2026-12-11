package com.aramirezochoa.nyamnyam.screen.game.run.creatures;

import com.aramirezochoa.nyamnyam.screen.game.room.CollisionWorld;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.DirectionType;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.VisionField;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.CollisionLayer;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.CombatShape;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeActor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeAngerComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeAttackComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeCombatComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeHurtboxes;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeIntentComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeResistanceComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeWearReceiver;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeSpriteRenderer;
import com.badlogic.gdx.graphics.Color;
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
        actor.addComponent(new RuntimeWearReceiver());
        actor.addComponent(new RuntimeCombatComponent(true));
        actor.addComponent(new RuntimeAngerComponent());
        switch (type) {
            case DUMMY -> {
                float zoneSize = actor.getTransform().size.x;
                actor.addComponent(new RuntimeHurtboxes(
                        CombatShape.localRectangle(new Rectangle(0, zoneSize / 4, zoneSize, zoneSize)),
                        CombatShape.localRectangle(new Rectangle(0, 7 * zoneSize / 4, zoneSize, zoneSize))));
                actor.addComponent(new CreatureBehaviorComponent(new FSMCreature(actor, CreatureAction.PATROL, null, null,
                        new RuntimeDummyPatrol(terrain, facing))));
                if (atlas != null) {
                    RuntimeSpriteRenderer sprite = new RuntimeSpriteRenderer(atlas.findRegion("WALKER_STAND"));
                    actor.setRenderer(new CreaturePresentationRenderer(sprite::render, new Color(0.9f, 0.6f, 0.35f, 1f)));
                }
            }
            case BOOF -> {
                actor.addComponent(RuntimeHurtboxes.body());
                addVision(actor, terrain, facing, BOOF_VISION_RANGE_TILES,
                        BOOF_VISION_HALF_ANGLE_DEGREES, BOOF_VISIBLE_SAMPLES);
                actor.getIntentComponent().getIntent().facing = facing;
                RuntimeAttackComponent attack = actor.addComponent(new RuntimeAttackComponent());
                actor.addComponent(new CreatureBehaviorComponent(new FSMCreature(actor, CreatureAction.PATROL, null, null,
                        new BoofBrain(attack))));
                if (atlas != null) {
                    BoofRenderer renderer = actor.addComponent(new BoofRenderer(atlas));
                    actor.setRenderer(new CreaturePresentationRenderer(renderer));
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
                actor.addComponent(new CreatureBehaviorComponent(
                        new FSMCreature(actor, CreatureAction.PATROL, null, null, brain)));
                if (atlas != null) {
                    String region = type == CreatureType.HOPPER ? "HOPPER_STAND" : "WALKER_STAND";
                    actor.setRenderer(new CreaturePresentationRenderer(new RuntimeWalkerRenderer(atlas.findRegion(region), type)));
                }
            }
        }
        actor.syncCollisionBounds();
        return actor;
    }

    private static void addVision(RuntimeActor actor, CollisionWorld terrain, DirectionType facing,
                                  float rangeTiles, float angle, int samples) {
        actor.addComponent(new RuntimeVisionDebugComponent(
                new VisionField(rangeTiles * terrain.getTileSize(), angle, samples), 0.75f)).setDirection(facing);
    }
}
