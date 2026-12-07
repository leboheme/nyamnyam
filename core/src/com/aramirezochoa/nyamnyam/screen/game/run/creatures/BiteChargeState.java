package com.aramirezochoa.nyamnyam.screen.game.run.creatures;

import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorBehaviorState;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorStateSignal;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeActor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeAttackBox;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeAttackComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeExecutionContext;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimePlayerComponent;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.BASIC_ENEMY_DAMAGE_HALVES;

/** Adds a single contact bite to a charge and closes it when the charge ends. */
final class BiteChargeState implements ActorBehaviorState<RuntimeActor, CreatureAction> {
    private final ChargeState charge;
    private final RuntimeAttackBox box;
    private RuntimeActor actor;
    private RuntimeAttackComponent attack;

    BiteChargeState(ChargeState charge, RuntimeAttackBox box) {
        this.charge = charge;
        this.box = box;
    }

    void aimAt(RuntimeActor source) { charge.aimAt(source); }

    @Override public CreatureAction key() { return charge.key(); }

    @Override public void enter(RuntimeActor actor) {
        this.actor = actor;
        charge.enter(actor);
        attack = actor.getComponent(RuntimeAttackComponent.class);
        attack.activate(box, actor.getIntentComponent().getIntent().facing,
                target -> target.getComponent(RuntimePlayerComponent.class) != null, 1, BASIC_ENEMY_DAMAGE_HALVES);
    }

    @Override public void exit() {
        attack.close();
        attack = null;
        actor = null;
        charge.exit();
    }

    @Override public ActorStateSignal update(float dt) {
        if (charge.hasRequiredFooting()) RuntimeExecutionContext.currentCombat().resolveAttack(actor, attack);
        return charge.update(dt);
    }

    @Override public int movementSign() { return charge.movementSign(); }
}
