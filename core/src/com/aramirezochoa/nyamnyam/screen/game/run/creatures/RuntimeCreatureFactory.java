package com.aramirezochoa.nyamnyam.screen.game.run.creatures;

import com.aramirezochoa.nyamnyam.screen.game.room.CollisionWorld;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.DirectionType;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.VisionField;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.CollisionLayer;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeActor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeActorBehavior;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeCombatComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeCombatSystem;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeIntentComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeVisionDebugComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeWorld;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.*;

/** Creates composed creature actors. */
public final class RuntimeCreatureFactory {
    private RuntimeCreatureFactory() { }

    public static RuntimeActor create(CreatureType type, float x, float y, int layoutSpawnIndex,
                                      DirectionType facing, CollisionWorld terrain, RuntimeWorld world,
                                      RuntimeCombatSystem combat, TextureAtlas atlas) {
        RuntimeActor actor = new RuntimeActor();
        actor.getTransform().set(x, y, type.getDimension().x, type.getDimension().y);
        actor.getCollision().layer = CollisionLayer.ENEMY;
        actor.getMotion().affectedByGravity = true;
        actor.addComponent(new RuntimeCreatureComponent(type, layoutSpawnIndex));
        actor.addComponent(new RuntimeIntentComponent());
        actor.addComponent(new RuntimeCombatComponent());
        switch (type) {
            case WALKER -> {
                addVision(actor, terrain, facing, WALKER_VISION_RANGE_TILES,
                        WALKER_VISION_HALF_ANGLE_DEGREES, WALKER_VISIBLE_SAMPLES);
                RuntimeWalkerController controller = new RuntimeWalkerController(terrain, world, combat, facing);
                RuntimeActorBehavior.attach(actor, controller);
                if (atlas != null) actor.setRenderer(new RuntimeWalkerRenderer(atlas.findRegion("WALKER_STAND"), controller));
            }
            case TURNER -> {
                addVision(actor, terrain, facing, TURNER_VISION_RANGE_TILES,
                        TURNER_VISION_HALF_ANGLE_DEGREES, TURNER_VISIBLE_SAMPLES);
                RuntimeTurnerController controller = new RuntimeTurnerController(terrain, world, combat, facing);
                RuntimeActorBehavior.attach(actor, controller);
                if (atlas != null) actor.setRenderer(new RuntimeTurnerRenderer(atlas.findRegion("TURNER_STAND"), controller));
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
