package com.aramirezochoa.nyamnyam.screen.game.run.creatures;

import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorStateMachine;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.DirectionType;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeActor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeAttackBox;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeAttackComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeExecutionContext;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimePlayerComponent;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.BOOF_CONTACT_DAMAGE_HALVES;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.BOOF_PAUSE_SECONDS;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.BOOF_WALK_MAX_SECONDS;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.BOOF_WALK_MIN_SECONDS;

/** Coordinates Boof's patrol and its body contact attack. */
final class BoofBrain implements CreatureBrain {
    private final PatrolState patrol = new PatrolState(BOOF_WALK_MIN_SECONDS, BOOF_WALK_MAX_SECONDS,
            BOOF_PAUSE_SECONDS);
    private final RuntimeAttackBox body = RuntimeAttackBox.body();
    private final RuntimeAttackComponent attack;
    private boolean contactActive;

    BoofBrain(RuntimeAttackComponent attack) {
        this.attack = attack;
    }

    @Override public void init(RuntimeActor actor, ActorStateMachine<RuntimeActor, CreatureAction> states) {
        states.register(patrol.key(), patrol);
        states.onExit(patrol.key(), owner -> {
            attack.close();
            contactActive = false;
        });
    }

    @Override public void update(RuntimeActor actor, ActorStateMachine<RuntimeActor, CreatureAction> states,
                                 float deltaTime) {
        states.update(actor, deltaTime);
        if (!states.is(patrol.key())) return;

        // A rejected impact also consumes the activation's contact.
        if (!contactActive || attack.contactCount() > 0) {
            attack.activate(body, DirectionType.RIGHT, target -> target.getComponent(RuntimePlayerComponent.class) != null,
                    1, BOOF_CONTACT_DAMAGE_HALVES);
            contactActive = true;
        }
        RuntimeExecutionContext.currentCombat().resolveAttack(actor, attack);
    }
}
