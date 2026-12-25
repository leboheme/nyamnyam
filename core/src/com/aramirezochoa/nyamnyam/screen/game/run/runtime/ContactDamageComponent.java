package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import java.util.function.Predicate;

/** Resolves a body's contact attack while its owner allows it. */
public record ContactDamageComponent(AttackComponent attack, int damageHalves, float wear,
                                     float cooldownSeconds, Predicate<Actor> enabled) implements ActorComponent {
    public static void attach(Actor owner, int damageHalves, float wear, float cooldownSeconds,
                              Predicate<Actor> enabled) {
        AttackComponent attack = owner.addComponent(new AttackComponent());
        owner.addComponent(new ContactDamageComponent(attack, damageHalves, wear, cooldownSeconds, enabled));
    }

    @Override public void update(float deltaTime, Actor owner) {
        if (!enabled.test(owner)) return;
        if (!attack.isContactActive()) attack.activateContact(CombatShape.body());
        RoomSimulationContext.currentCombat().resolveContactAttack(owner, attack, damageHalves, wear, cooldownSeconds);
    }
}
