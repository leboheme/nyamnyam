package com.aramirezochoa.nyamnyam.screen.game.run.creatures;

import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Actor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.ActorComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RoomSimulationContext;

/** Deals damage when a creature's physical body overlaps the player's vulnerable area. */
record ContactDamageComponent(int damageHalves) implements ActorComponent {
    @Override public void update(float deltaTime, Actor owner) {
        CreatureAction action = owner.getComponent(CreatureBehaviorComponent.class).currentAction();
        if (action == CreatureAction.HURT || action == CreatureAction.DEFEATED || action == CreatureAction.EXPLODE) return;
        // A grounded Walker X charge resolves its contact by detonating during the physics step.
        if (action == CreatureAction.CHARGE && owner.getMotion().grounded
                && owner.getComponent(CreatureComponent.class).getType() == CreatureType.WALKER_X) return;
        Actor player = RoomSimulationContext.currentPlayer();
        if (player != null) RoomSimulationContext.currentCombat().resolveBodyContact(owner, player, damageHalves);
    }
}
