package com.aramirezochoa.nyamnyam.screen.game.run.creature;

import com.aramirezochoa.nyamnyam.screen.game.core.entity.avatar.types.DirectionType;

/** Per-individual decisions, composed by a Creature rather than inherited by species classes. */
public interface CreatureBehavior {
    void init(Creature creature);
    void update(float deltaTime);
    CreatureAction getAction();
    default DirectionType getFacingOverride(Creature creature) { return null; }
    void onWallContact();
    default void onCreatureAttack(Creature attacker) { }
}
