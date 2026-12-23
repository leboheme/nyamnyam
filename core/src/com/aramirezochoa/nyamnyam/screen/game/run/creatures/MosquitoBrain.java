package com.aramirezochoa.nyamnyam.screen.game.run.creatures;

import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorStateMachine;
import com.aramirezochoa.nyamnyam.screen.game.run.ai.AiQueries;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Actor;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.*;

/** Pursues through the air graph and charges when the player is close. */
final class MosquitoBrain implements CreatureBrain {
    private final AirPursuitState flight = new AirPursuitState();
    private final WaitState warning = new WaitState(CreatureAction.BITE_WARNING, MOSQUITO_WARNING_SECONDS);
    private final AirChargeState charge = new AirChargeState(MOSQUITO_CHARGE_SECONDS,
            MOSQUITO_CHARGE_SPEED / MOSQUITO_FLY_SPEED);
    private final Vector2 player = new Vector2();
    private float cooldown;

    @Override public void init(Actor actor, ActorStateMachine<Actor, CreatureAction> states) {
        states.register(flight.key(), flight);
        states.register(warning.key(), warning);
        states.register(charge.key(), charge);
        states.onEnd(warning.key(), charge.key());
        states.onEnd(charge.key(), flight.key());
        states.onExit(charge.key(), owner -> cooldown = MOSQUITO_ATTACK_COOLDOWN_SECONDS);
    }

    @Override public void update(Actor actor, ActorStateMachine<Actor, CreatureAction> states, float dt) {
        if (states.is(flight.key())) {
            cooldown = Math.max(0, cooldown - dt);
            Rectangle bounds = actor.getCollision().bounds;
            if (cooldown == 0 && !actor.getCollision().isRecoveringTerrain() && AiQueries.playerCenter(player)
                    && player.dst2(bounds.x + bounds.width / 2, bounds.y + bounds.height / 2)
                    <= MOSQUITO_ATTACK_RANGE_METERS * MOSQUITO_ATTACK_RANGE_METERS) {
                states.transitionTo(warning.key(), actor);
                return;
            }
        }
        states.update(actor, dt);
    }
}
