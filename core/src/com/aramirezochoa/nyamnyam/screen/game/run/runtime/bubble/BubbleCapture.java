package com.aramirezochoa.nyamnyam.screen.game.run.runtime.bubble;

import com.aramirezochoa.nyamnyam.Constant;
import com.aramirezochoa.nyamnyam.screen.game.room.CollisionWorld;
import com.aramirezochoa.nyamnyam.screen.game.room.TerrainCollisionProfile;
import com.aramirezochoa.nyamnyam.screen.game.room.TerrainQueries;
import com.aramirezochoa.nyamnyam.screen.game.run.creatures.CreatureBehaviorComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.creatures.CreatureComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.creatures.CreatureType;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Actor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.ActorComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.ActorWorld;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.CombatComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.ResistanceComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RoomSimulationContext;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Transform;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.BUBBLE_ATTRACTION_SPEED;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.BUBBLE_SPAWN_ADJUSTMENT;

/** Holds a suspended creature and resolves its release or remate when the bubble ends. */
public final class BubbleCapture implements ActorComponent {
    private final Actor captive;
    private final Actor captor;

    private BubbleCapture(Actor captive, Actor captor) {
        this.captive = captive;
        this.captor = captor;
    }

    /** Species used to select the suspended creature's presentation. */
    public CreatureType getCreatureType() {
        return captive.getComponent(CreatureComponent.class).getType();
    }

    public static boolean trap(Actor target, Actor captor, TextureAtlas atlas) {
        if (target.getComponent(CreatureComponent.class) == null) return false;
        CombatComponent combat = target.getComponent(CombatComponent.class);
        if (combat != null && !combat.isActive()) return false;

        ActorWorld world = RoomSimulationContext.currentWorld();
        CollisionWorld terrain = RoomSimulationContext.currentTerrain();
        CollisionWorld clearance = TerrainCollisionProfile.SOLID_ONLY.view(terrain);
        Vector2 position = new Vector2();

        Rectangle body = target.getCollision().bounds;
        float width = Constant.BUBBLE_DIMENSION.x;
        float height = Constant.BUBBLE_DIMENSION.y;
        float x = body.x + (body.width - width) / 2f;
        float y = body.y + Math.max(0, (body.height - height) / 2f);
        if (!TerrainQueries.findFreePosition(clearance, x, y, width, height,
                BUBBLE_SPAWN_ADJUSTMENT, BUBBLE_SPAWN_ADJUSTMENT, position)) {
            // A creature can fit in a passage that is too narrow for a standard bubble.
            width = Math.min(width, body.width);
            height = Math.min(height, body.height);
            x = body.x + (body.width - width) / 2f;
            if (!TerrainQueries.findFreePosition(clearance, x, y, width, height,
                    BUBBLE_SPAWN_ADJUSTMENT, BUBBLE_SPAWN_ADJUSTMENT, position)) return false;
        }

        Actor bubble = BubbleFactory.bubble(position.x, position.y, BubbleType.NORMAL,
                atlas, world, terrain);
        bubble.getTransform().size.set(width, height);
        bubble.syncCollisionBounds();
        bubble.addComponent(new BubbleCapture(target, captor));
        bubble.getComponent(BubbleMotor.class).getImpulse().y = BUBBLE_ATTRACTION_SPEED;
        CreatureComponent creature = target.getComponent(CreatureComponent.class);
        if (creature != null && creature.getMood() == CreatureComponent.Mood.ANGRY) {
            creature.setMood(CreatureComponent.Mood.NEUTRAL, 0);
        }
        target.getMotion().clear();
        target.getCollision().active = false;
        target.getLifecycle().deactivate();
        world.add(bubble);
        CreatureBehaviorComponent behavior = target.getComponent(CreatureBehaviorComponent.class);
        if (behavior != null) behavior.resetBehavior(target);
        return true;
    }

    void resolve(Actor bubble, CollisionWorld terrain, boolean expired, Actor source) {
        if (captive.getLifecycle().isRemovalRequested()) return;
        CombatComponent combat = captive.getComponent(CombatComponent.class);
        if (combat != null && !combat.isActive()) return;

        // Keep the original position as a fallback if the creature cannot fit beside the bubble.
        Rectangle body = bubble.getCollision().bounds;
        Transform transform = captive.getTransform();
        float x = body.x + (body.width - transform.size.x) / 2f;
        float y = body.y;
        Vector2 position = new Vector2();
        CollisionWorld clearance = captive.getCollision().terrainProfile.view(terrain);
        if (TerrainQueries.findFreePosition(clearance, x, y, transform.size.x, transform.size.y,
                BUBBLE_SPAWN_ADJUSTMENT, BUBBLE_SPAWN_ADJUSTMENT, position)) {
            transform.position.set(position);
        }
        captive.syncCollisionBounds();
        captive.capturePreviousCollisionBounds();
        captive.getCollision().active = true;
        captive.getLifecycle().reset();
        CreatureBehaviorComponent behavior = captive.getComponent(CreatureBehaviorComponent.class);
        if (!expired) {
            if (combat != null) combat.requestDefeat(source == null ? captor : source);
            return;
        }

        ResistanceComponent resistance = captive.getComponent(ResistanceComponent.class);
        if (resistance != null) resistance.restoreHalf();
        if (behavior != null) {
            behavior.angry(captive);
            behavior.onBurstReleased(captive);
        }
    }
}
