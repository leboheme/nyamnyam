package com.aramirezochoa.nyamnyam.screen.game.run.creatures;

import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorStateMachine;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Actor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.ContactHandler;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.player.PlayerComponent;
import com.badlogic.gdx.math.Rectangle;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.*;

/**
 * Orchestrates Walker X's patrol, charge and explosion.
 */
final class WalkerXBrain implements CreatureBrain {
    private final PatrolState patrol = new PatrolState(WALKER_MOVE_MIN_SECONDS, WALKER_MOVE_MAX_SECONDS,
            WALKER_OBSERVE_SIDE_SECONDS);
    private final ChargeState charge = new ChargeState(WALKER_RUN_SPEED_FACTOR, Float.POSITIVE_INFINITY, true);
    private final WalkerExplosionState explosion = new WalkerExplosionState();

    @Override
    public void init(Actor actor, ActorStateMachine<Actor, CreatureAction> states) {
        states.register(patrol.key(), patrol);
        states.register(charge.key(), charge);
        states.register(explosion.key(), explosion);
        states.onEnd(charge.key(), patrol.key());
        actor.addComponent(new ContactHandler() {
            @Override
            public boolean copyOtherContactBounds(Actor other, Rectangle before, Rectangle now) {
                return states.is(charge.key()) && isPlayer(other)
                        && ContactHandler.super.copyOtherContactBounds(other, before, now);
            }

            @Override
            public void onContact(Actor owner, Actor other, boolean otherRebounded) {
                if (states.is(charge.key()) && owner.getMotion().grounded && isPlayer(other)) {
                    states.transitionTo(explosion.key(), owner);
                }
            }
        });
    }

    @Override
    public boolean onHit(Actor actor, ActorStateMachine<Actor, CreatureAction> states,
                         Actor source) {
        return states.is(charge.key()) || charge(actor, states, source);
    }

    @Override
    public void onWear(Actor actor, ActorStateMachine<Actor, CreatureAction> states,
                       Actor source, float remaining) {
        if (remaining == 0) states.transitionTo(explosion.key(), actor);
        else charge(actor, states, source);
    }

    private boolean charge(Actor actor, ActorStateMachine<Actor, CreatureAction> states,
                           Actor source) {
        if (source == null || !states.is(patrol.key())) return false;
        charge.aimAt(source);
        return states.transitionTo(charge.key(), actor);
    }

    private static boolean isPlayer(Actor actor) {
        return actor.getComponent(PlayerComponent.class) != null;
    }
}
