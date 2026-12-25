package com.aramirezochoa.nyamnyam.screen.game.run.creatures;

import com.aramirezochoa.nyamnyam.screen.game.room.CollisionWorld;
import com.aramirezochoa.nyamnyam.screen.game.room.TerrainCollisionProfile;
import com.aramirezochoa.nyamnyam.screen.game.run.BubbleTerrain;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.projectile.SalivaProjectile;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.DirectionType;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.VisionField;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Actor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.ActorWorld;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.AirRecoveryComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.CollisionLayer;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.CombatComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.CombatShape;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.ContactDamageComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.DamageLayer;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.GroundMovement;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Hurtboxes;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.IntentComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.ResistanceComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.VisionDebugComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.WearReceiver;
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
        boolean fly = type == CreatureType.FLY_BLACK || type == CreatureType.FLY_GREEN || type == CreatureType.FLY_RED;
        actor.getMotion().affectedByGravity = !fly;
        actor.addComponent(new CreatureComponent(type, layoutSpawnIndex));
        actor.addComponent(DamageLayer.CREATURE);
        if (!fly) actor.addComponent(new GroundMovement(CREATURE_GROUND_ACCELERATION_SECONDS,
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
            }
            case BOOF -> {
                actor.addComponent(Hurtboxes.body());
                addVision(actor, terrain, facing, BOOF_VISION_RANGE_METERS,
                        BOOF_VISION_HALF_ANGLE_DEGREES, BOOF_VISIBLE_SAMPLES, false);
                actor.getIntentComponent().getIntent().facing = facing;
                actor.addComponent(new CreatureBehaviorComponent(new FSMCreature(actor, CreatureAction.PATROL, null,
                        new BoofBrain())));
                addContactDamage(actor, BOOF_CONTACT_DAMAGE_HALVES);
            }
            case FLY_BLACK, FLY_GREEN, FLY_RED -> {
                actor.getCollision().terrainProfile = TerrainCollisionProfile.FULL_CELL;
                if (type != CreatureType.FLY_RED) {
                    actor.addComponent(new AirRecoveryComponent(type != CreatureType.FLY_BLACK));
                }
                actor.addComponent(Hurtboxes.body());
                actor.getIntentComponent().getIntent().facing = facing;
                CreatureBrain brain = type == CreatureType.FLY_RED ? new MosquitoBrain(joinRedSwarm(world, actor))
                        : new FlyBrain(type == CreatureType.FLY_GREEN);
                CreatureAction initial = type == CreatureType.FLY_BLACK ? CreatureAction.THINK : CreatureAction.FLY;
                actor.addComponent(new CreatureBehaviorComponent(new FSMCreature(actor, initial, null, brain)));
                if (type != CreatureType.FLY_BLACK) addContactDamage(actor, BASIC_ENEMY_DAMAGE_HALVES);
            }
            case FOLL -> {
                actor.addComponent(Hurtboxes.body());
                actor.getIntentComponent().getIntent().facing = facing;
                BubbleTerrain shotTerrain = new BubbleTerrain(terrain);
                actor.addComponent(new CreatureBehaviorComponent(new FSMCreature(actor, CreatureAction.PATROL, null,
                        new FollBrain(shooter -> SalivaProjectile.spawn(shooter, world, shotTerrain, atlas)))));
                addContactDamage(actor, BASIC_ENEMY_DAMAGE_HALVES);
            }
            case BANQUI -> {
                actor.addComponent(Hurtboxes.body());
                actor.getIntentComponent().getIntent().facing = facing;
                actor.addComponent(new CreatureBehaviorComponent(
                        new FSMCreature(actor, CreatureAction.RECOVER, null, new BanquiBrain())));
                addContactDamage(actor, BASIC_ENEMY_DAMAGE_HALVES);
            }
            case WALKER, WALKER_B, WALKER_X, HOPPER -> {
                actor.addComponent(Hurtboxes.body());
                actor.getIntentComponent().getIntent().facing = facing;
                CreatureBrain brain = switch (type) {
                    case WALKER -> new WalkerBrain();
                    case WALKER_B -> new WalkerBBrain();
                    case WALKER_X -> new WalkerXBrain();
                    case HOPPER -> {
                        addVision(actor, terrain, facing, HOPPER_VISION_RANGE_METERS,
                                HOPPER_VISION_HALF_ANGLE_DEGREES, HOPPER_VISIBLE_SAMPLES, true);
                        yield new HopperBrain();
                    }
                    default -> throw new IllegalStateException("Expected a Walker variant or Hopper");
                };
                actor.addComponent(new CreatureBehaviorComponent(
                        new FSMCreature(actor, CreatureAction.PATROL, null, brain)));
                addContactDamage(actor, BASIC_ENEMY_DAMAGE_HALVES);
            }
        }
        if (atlas != null) {
            CreatureSpriteRenderer sprite = actor.addComponent(new CreatureSpriteRenderer(atlas, type));
            actor.setRenderer(new CreaturePresentationRenderer(sprite));
        }
        actor.syncCollisionBounds();
        return actor;
    }

    private static void addContactDamage(Actor actor, int damageHalves) {
        CreatureBehaviorComponent behavior = actor.getComponent(CreatureBehaviorComponent.class);
        boolean explosive = actor.getComponent(CreatureComponent.class).getType() == CreatureType.WALKER_X;
        ContactDamageComponent.attach(actor, damageHalves, 0, 0, owner -> switch (behavior.currentAction()) {
            case HURT, DEFEATED, EXPLODE -> false;
            case CHARGE -> !explosive || !owner.getMotion().grounded;
            default -> true;
        });
    }

    private static RedFlySwarm joinRedSwarm(ActorWorld world, Actor member) {
        RedFlySwarm swarm = null;
        for (Actor actor : world.getActors()) {
            RedFlySwarmMember other = actor.getComponent(RedFlySwarmMember.class);
            if (other != null && !actor.getLifecycle().isRemovalRequested()) {
                swarm = other.getSwarm();
                break;
            }
        }
        if (swarm == null) swarm = new RedFlySwarm();
        member.addComponent(new RedFlySwarmMember(swarm, member));
        return swarm;
    }

    private static void addVision(Actor actor, CollisionWorld terrain, DirectionType facing,
                                  float rangeMeters, float angle, int samples, boolean bilateral) {
        actor.addComponent(new VisionDebugComponent(
                new VisionField(rangeMeters, angle, samples), 0.75f, bilateral)).setDirection(facing);
    }
}
