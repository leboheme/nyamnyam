package com.aramirezochoa.nyamnyam.screen.game.run.creatures;

import com.aramirezochoa.nyamnyam.screen.game.room.CollisionWorld;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.DirectionType;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.VisionField;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Actor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.ActorWorld;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.AttackComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.CollisionLayer;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.CombatComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.CombatShape;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.GroundMovement;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Hurtboxes;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.IntentComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.ResistanceComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.SpriteRenderer;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.VisionDebugComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.WearReceiver;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.math.Rectangle;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.*;

/** Creates composed creature actors. */
public final class CreatureFactory {
    private CreatureFactory() { }

    public static Actor create(CreatureType type, float x, float y, int layoutSpawnIndex,
                                      DirectionType facing, CollisionWorld terrain, ActorWorld world, TextureAtlas atlas) {
        Actor actor = new Actor();
        actor.getTransform().set(x, y, type.getDimension().x, type.getDimension().y);
        actor.getCollision().layer = CollisionLayer.ENEMY;
        actor.getMotion().affectedByGravity = true;
        actor.addComponent(new CreatureComponent(type, layoutSpawnIndex));
        actor.addComponent(new GroundMovement(CREATURE_GROUND_ACCELERATION_SECONDS,
                CREATURE_GROUND_BRAKING_SECONDS));
        actor.addComponent(new IntentComponent());
        actor.addComponent(new ResistanceComponent(type.getResistance()));
        actor.addComponent(new WearReceiver());
        actor.addComponent(new CombatComponent(true));
        switch (type) {
            case DUMMY -> {
                float zoneSize = actor.getTransform().size.x;
                actor.addComponent(new Hurtboxes(
                        CombatShape.localRectangle(new Rectangle(0, zoneSize / 4, zoneSize, zoneSize)),
                        CombatShape.localRectangle(new Rectangle(0, 7 * zoneSize / 4, zoneSize, zoneSize))));
                actor.addComponent(new CreatureBehaviorComponent(new FSMCreature(actor, CreatureAction.PATROL, null,
                        new DummyPatrol(facing))));
                if (atlas != null) {
                    SpriteRenderer sprite = new SpriteRenderer(atlas.findRegion("WALKER_STAND"));
                    actor.setRenderer(new CreaturePresentationRenderer(sprite::render, new Color(0.9f, 0.6f, 0.35f, 1f)));
                }
            }
            case BOOF -> {
                actor.addComponent(Hurtboxes.body());
                addVision(actor, terrain, facing, BOOF_VISION_RANGE_TILES,
                        BOOF_VISION_HALF_ANGLE_DEGREES, BOOF_VISIBLE_SAMPLES);
                actor.getIntentComponent().getIntent().facing = facing;
                AttackComponent attack = actor.addComponent(new AttackComponent());
                actor.addComponent(new CreatureBehaviorComponent(new FSMCreature(actor, CreatureAction.PATROL, null,
                        new BoofBrain(attack))));
                if (atlas != null) {
                    BoofRenderer renderer = actor.addComponent(new BoofRenderer(atlas));
                    actor.setRenderer(new CreaturePresentationRenderer(renderer));
                }
            }
            case WALKER, WALKER_B, WALKER_X, HOPPER -> {
                actor.addComponent(Hurtboxes.body());
                actor.getIntentComponent().getIntent().facing = facing;
                CreatureBrain brain = switch (type) {
                    case WALKER -> new WalkerBrain();
                    case WALKER_B -> {
                        actor.addComponent(new AttackComponent());
                        yield new WalkerBBrain();
                    }
                    case WALKER_X -> new WalkerXBrain();
                    case HOPPER -> {
                        actor.addComponent(new AttackComponent());
                        addVision(actor, terrain, facing, HOPPER_VISION_RANGE_TILES,
                                HOPPER_VISION_HALF_ANGLE_DEGREES, HOPPER_VISIBLE_SAMPLES);
                        yield new HopperBrain();
                    }
                    default -> throw new IllegalStateException("Expected a Walker variant or Hopper");
                };
                actor.addComponent(new CreatureBehaviorComponent(
                        new FSMCreature(actor, CreatureAction.PATROL, null, brain)));
                if (atlas != null) {
                    String region = type == CreatureType.HOPPER ? "HOPPER_STAND" : "WALKER_STAND";
                    actor.setRenderer(new CreaturePresentationRenderer(new WalkerRenderer(atlas.findRegion(region), type)));
                }
            }
        }
        actor.syncCollisionBounds();
        return actor;
    }

    private static void addVision(Actor actor, CollisionWorld terrain, DirectionType facing,
                                  float rangeTiles, float angle, int samples) {
        actor.addComponent(new VisionDebugComponent(
                new VisionField(rangeTiles * terrain.getTileSize(), angle, samples), 0.75f)).setDirection(facing);
    }
}
