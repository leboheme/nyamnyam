package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

/** Receives a radial impact after combat has resolved its range. */
public interface ExplosionReceiver extends ActorComponent {
    boolean onExplosionHit(Actor owner, Actor source, int damageHalves);
}
