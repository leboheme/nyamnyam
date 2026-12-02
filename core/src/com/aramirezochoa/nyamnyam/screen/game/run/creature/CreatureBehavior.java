package com.aramirezochoa.nyamnyam.screen.game.run.creature;

/** Per-individual decisions, composed by a Creature rather than inherited by species classes. */
public interface CreatureBehavior {
    void init(Creature creature);
    void update(float deltaTime);
    CreatureAction getAction();
    void onWallContact();
    default void onCreatureAttack(Creature attacker) { }
}
