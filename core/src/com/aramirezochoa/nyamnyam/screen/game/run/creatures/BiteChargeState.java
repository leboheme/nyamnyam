package com.aramirezochoa.nyamnyam.screen.game.run.creatures;

import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorBehaviorState;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorStateSignal;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Actor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.AttackComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.CombatShape;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RoomSimulationContext;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.player.PlayerComponent;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.BASIC_ENEMY_DAMAGE_HALVES;

/** Adds a single contact bite to a charge and closes it when the charge ends. */
final class BiteChargeState implements ActorBehaviorState<Actor, CreatureAction> {
    private final ChargeState charge;
    private final CombatShape box;
    private Actor actor;
    private AttackComponent attack;

    BiteChargeState(ChargeState charge, CombatShape box) {
        this.charge = charge;
        this.box = box;
    }

    void aimAt(Actor source) { charge.aimAt(source); }

    @Override public CreatureAction key() { return charge.key(); }

    @Override public void enter(Actor actor) {
        this.actor = actor;
        charge.enter(actor);
        attack = actor.getComponent(AttackComponent.class);
        attack.activate(box, actor.getIntentComponent().getIntent().facing,
                target -> target.getComponent(PlayerComponent.class) != null, 1, BASIC_ENEMY_DAMAGE_HALVES);
    }

    @Override public void exit() {
        attack.close();
        attack = null;
        actor = null;
        charge.exit();
    }

    @Override public ActorStateSignal update(float dt) {
        if (charge.hasRequiredFooting()) RoomSimulationContext.currentCombat().resolveAttack(actor, attack);
        return charge.update(dt);
    }

    @Override public int movementSign() { return charge.movementSign(); }
}
