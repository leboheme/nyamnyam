package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.aramirezochoa.nyamnyam.screen.game.core.CollisionLayer;
import com.aramirezochoa.nyamnyam.screen.game.run.creature.CreatureType;

/** Creates composed creature actors without using the legacy EntityFactory. */
public final class RuntimeCreatureFactory {
    private RuntimeCreatureFactory() { }

    public static RuntimeActor walker(float x, float y) {
        RuntimeActor actor = new RuntimeActor();
        CreatureType type = CreatureType.WALKER;
        actor.getTransform().set(x, y, type.getDimension().x, type.getDimension().y);
        actor.getCollision().layer = CollisionLayer.ENEMY;
        actor.addComponent(new RuntimeCreatureComponent(type));
        actor.addComponent(new RuntimeIntentComponent());
        actor.addComponent(new RuntimeCombatComponent());
        actor.addComponent(new RuntimeActorBehavior(new RuntimeWalkerController()));
        actor.syncCollisionBounds();
        return actor;
    }
}
