package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

/** Accepts a projectile contact after the combat system checks the damage layers. */
public interface ProjectileReceiver extends ActorComponent {
    boolean onProjectileHit(Actor owner, Actor projectile);
}
