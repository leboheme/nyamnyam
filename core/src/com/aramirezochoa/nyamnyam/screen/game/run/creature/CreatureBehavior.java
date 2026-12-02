package com.aramirezochoa.nyamnyam.screen.game.run.creature;

import com.aramirezochoa.nyamnyam.screen.game.core.entity.avatar.types.DirectionType;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorController;

/** Per-individual decisions, composed by a Creature rather than inherited by species classes. */
public interface CreatureBehavior extends ActorController<Creature> {
    CreatureAction getAction();
    default DirectionType getFacingOverride(Creature creature) { return null; }
    void onWallContact();
    default void onCreatureAttack(Creature attacker) { }
}
