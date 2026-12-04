package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.aramirezochoa.nyamnyam.screen.game.core.CollisionLayer;
import com.aramirezochoa.nyamnyam.screen.game.core.CollisionWorld;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.avatar.types.DirectionType;
import com.aramirezochoa.nyamnyam.screen.game.core.perception.VisionField;
import com.aramirezochoa.nyamnyam.screen.game.run.creature.CreatureType;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.WALKER_VISION_HALF_ANGLE_DEGREES;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.WALKER_VISION_RANGE_TILES;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.WALKER_VISIBLE_SAMPLES;

/** Creates composed creature actors without using the legacy EntityFactory. */
public final class RuntimeCreatureFactory {
    private RuntimeCreatureFactory() { }

    public static RuntimeActor create(CreatureType type, float x, float y, int layoutSpawnIndex,
                                      DirectionType facing, CollisionWorld terrain, RuntimeWorld world,
                                      RuntimeCombatSystem combat, TextureAtlas atlas) {
        return switch (type) {
            case WALKER -> walker(x, y, layoutSpawnIndex, facing, terrain, world, combat, atlas);
        };
    }

    private static RuntimeActor walker(float x, float y, int layoutSpawnIndex, DirectionType facing,
                                      CollisionWorld terrain, RuntimeWorld world,
                                      RuntimeCombatSystem combat, TextureAtlas atlas) {
        RuntimeActor actor = new RuntimeActor();
        CreatureType type = CreatureType.WALKER;
        actor.getTransform().set(x, y, type.getDimension().x, type.getDimension().y);
        actor.getCollision().layer = CollisionLayer.ENEMY;
        actor.getMotion().affectedByGravity = true;
        actor.addComponent(new RuntimeCreatureComponent(type, layoutSpawnIndex));
        actor.addComponent(new RuntimeIntentComponent());
        actor.addComponent(new RuntimeVisionDebugComponent(new VisionField(
                WALKER_VISION_RANGE_TILES * terrain.getTileSize(),
                WALKER_VISION_HALF_ANGLE_DEGREES, WALKER_VISIBLE_SAMPLES), 0.75f)).setDirection(facing);
        actor.addComponent(new RuntimeCombatComponent());
        RuntimeWalkerController controller = new RuntimeWalkerController(terrain, world, combat, facing);
        RuntimeActorBehavior.attach(actor, controller);
        if (atlas != null) actor.setRenderer(new RuntimeWalkerRenderer(atlas.findRegion("WALKER_STAND"), controller));
        actor.syncCollisionBounds();
        return actor;
    }
}
