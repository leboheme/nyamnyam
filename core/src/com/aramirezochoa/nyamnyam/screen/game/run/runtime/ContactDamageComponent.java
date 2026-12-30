package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.aramirezochoa.nyamnyam.screen.game.run.creatures.CreatureComponent;
import java.util.function.Predicate;

/** Resolves a body's contact attack while its owner allows it. */
public record ContactDamageComponent(AttackComponent attack, float damage,
                                     float cooldownSeconds, Predicate<Actor> enabled) implements ActorComponent {
    public static void attach(Actor owner, float damage, float cooldownSeconds,
                              Predicate<Actor> enabled) {
        AttackComponent attack = owner.addComponent(new AttackComponent());
        owner.addComponent(new ContactDamageComponent(attack, damage, cooldownSeconds, enabled));
    }

    @Override public void update(float deltaTime, Actor owner) {
        if (!enabled.test(owner)) return;
        if (!attack.isContactActive()) attack.activateContact(CombatShape.body());
        CreatureComponent creature = owner.getComponent(CreatureComponent.class);
        float impact = creature == null ? damage : creature.attackDamage(damage);
        RoomSimulationContext.currentCombat().resolveContactAttack(owner, attack, impact, cooldownSeconds);
    }
}
