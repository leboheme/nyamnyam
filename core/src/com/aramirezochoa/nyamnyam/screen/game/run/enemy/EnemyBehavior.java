package com.aramirezochoa.nyamnyam.screen.game.run.enemy;

import com.aramirezochoa.nyamnyam.screen.game.core.entity.state.avatar.enemy.EnemyState;
import com.aramirezochoa.nyamnyam.screen.game.run.creature.Creature;

/** Active JSON enemy behavior; terrain contacts do not prescribe a reaction. */
public abstract class EnemyBehavior extends EnemyState {

    public abstract void onWallContact();

    /** A deliberate creature attack, distinct from passive body contact. */
    public void onCreatureAttack(Creature attacker) { }
}
