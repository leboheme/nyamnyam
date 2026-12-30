package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

/** Returns true when the target accepts the impact. For projectiles, source is the projectile itself. */
public interface Health extends ActorComponent {
    boolean receiveDamage(Actor owner, Actor source, DamageType type, float damage);
}
