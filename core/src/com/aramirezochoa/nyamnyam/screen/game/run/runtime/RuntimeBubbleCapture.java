package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.aramirezochoa.nyamnyam.Constant;
import com.aramirezochoa.nyamnyam.screen.game.run.BubbleTerrain;
import com.aramirezochoa.nyamnyam.screen.game.run.creatures.RuntimeFSMCreatureController;
import com.aramirezochoa.nyamnyam.screen.game.run.creatures.CreatureType;
import com.aramirezochoa.nyamnyam.screen.game.run.creatures.RuntimeCreatureComponent;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.BUBBLE_ATTRACTION_SPEED;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.BUBBLE_SPAWN_ADJUSTMENT;

/** Holds a suspended creature and resolves its release or remate when the bubble ends. */
final class RuntimeBubbleCapture implements RuntimeComponent {
    private final RuntimeActor captive;
    private final RuntimeActor captor;

    private RuntimeBubbleCapture(RuntimeActor captive, RuntimeActor captor) {
        this.captive = captive;
        this.captor = captor;
    }

    static boolean trap(RuntimeActor target, RuntimeActor captor, TextureAtlas atlas) {
        RuntimeCreatureComponent creature = target.getComponent(RuntimeCreatureComponent.class);
        if (creature == null || creature.getType() == CreatureType.WALKER_X) return false;
        RuntimeCombatComponent combat = target.getComponent(RuntimeCombatComponent.class);
        if (combat != null && !combat.isActive()) return false;

        RuntimeWorld world = RuntimeExecutionContext.currentWorld();
        BubbleTerrain terrain = new BubbleTerrain(RuntimeExecutionContext.currentTerrain());
        Vector2 position = new Vector2();

        Rectangle body = target.getCollision().bounds;
        float width = Constant.CANDY_DIMENSION.x;
        float height = Constant.CANDY_DIMENSION.y;
        float x = body.x + (body.width - width) / 2f;
        float y = body.y + Math.max(0, (body.height - height) / 2f);
        if (!terrain.findFreePosition(x, y, width, height,
                BUBBLE_SPAWN_ADJUSTMENT, BUBBLE_SPAWN_ADJUSTMENT, position)) {
            // A creature can fit in a passage that is too narrow for a standard bubble.
            width = Math.min(width, body.width);
            height = Math.min(height, body.height);
            x = body.x + (body.width - width) / 2f;
            if (!terrain.findFreePosition(x, y, width, height,
                    BUBBLE_SPAWN_ADJUSTMENT, BUBBLE_SPAWN_ADJUSTMENT, position)) return false;
        }

        RuntimeActor bubble = RuntimeBubbleFactory.bubble(position.x, position.y, RuntimeBubbleType.NORMAL,
                atlas, world, terrain);
        bubble.getTransform().size.set(width, height);
        bubble.syncCollisionBounds();
        bubble.addComponent(new RuntimeBubbleCapture(target, captor));
        bubble.getComponent(RuntimeBubbleMotor.class).getImpulse().y = BUBBLE_ATTRACTION_SPEED;
        RuntimeAngerComponent anger = target.getComponent(RuntimeAngerComponent.class);
        if (anger != null && anger.isAngry()) anger.stop(target);
        target.getMotion().clear();
        target.getCollision().active = false;
        target.getLifecycle().deactivate();
        world.add(bubble);
        RuntimeFSMCreatureController controller = target.getComponent(RuntimeFSMCreatureController.class);
        if (controller != null) controller.onCaptured(target);
        return true;
    }

    void resolve(RuntimeActor bubble, BubbleTerrain terrain, boolean expired, RuntimeActor source, float damage) {
        if (captive.getLifecycle().isRemovalRequested()) return;
        RuntimeCombatComponent combat = captive.getComponent(RuntimeCombatComponent.class);
        if (combat != null && !combat.isActive()) return;

        // Keep the original position as a fallback if the creature cannot fit beside the bubble.
        Rectangle body = bubble.getCollision().bounds;
        RuntimeTransform transform = captive.getTransform();
        float x = body.x + (body.width - transform.size.x) / 2f;
        float y = body.y;
        Vector2 position = new Vector2();
        if (terrain.findFreePosition(x, y, transform.size.x, transform.size.y,
                BUBBLE_SPAWN_ADJUSTMENT, BUBBLE_SPAWN_ADJUSTMENT, position)) {
            transform.position.set(position);
        }
        captive.syncCollisionBounds();
        captive.capturePreviousCollisionBounds();
        captive.getCollision().active = true;
        captive.getLifecycle().reset();
        RuntimeFSMCreatureController controller = captive.getComponent(RuntimeFSMCreatureController.class);
        if (expired) {
            RuntimeAngerComponent anger = captive.getComponent(RuntimeAngerComponent.class);
            if (anger != null) anger.start(captive);
            if (controller != null) controller.onReleased(captive);
            return;
        }

        RuntimeWearReceiver wear = captive.getComponent(RuntimeWearReceiver.class);
        if (wear != null) wear.receiveWear(captive, source == null ? captor : source, damage);
        if (controller != null && (combat == null || combat.isActive())) controller.onBurstReleased(captive);
    }
}
