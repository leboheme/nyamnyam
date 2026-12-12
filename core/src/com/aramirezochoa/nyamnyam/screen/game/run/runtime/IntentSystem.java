package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.aramirezochoa.nyamnyam.screen.game.run.creatures.CreatureAction;
import com.aramirezochoa.nyamnyam.screen.game.run.creatures.CreatureBehaviorComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.creatures.CreatureComponent;

/** Translates per-frame intentions into motion targets before physics resolves them. */
public final class IntentSystem {
    public void apply(ActorWorld world, float deltaTime) {
        for (Actor actor : world.getActors()) {
            if (!actor.getLifecycle().isActive()) continue;
            IntentComponent component = actor.getIntentComponent();
            if (component == null) continue;
            Intent intent = component.getIntent();
            CreatureComponent creature = actor.getComponent(CreatureComponent.class);
            if (creature != null) {
                Motion motion = actor.getMotion();
                float walkSpeed = creature.getWalkSpeed();
                float target = intent.horizontal * walkSpeed;
                GroundMovement groundMovement = actor.getComponent(GroundMovement.class);
                CreatureBehaviorComponent behavior = actor.getComponent(CreatureBehaviorComponent.class);
                if (groundMovement != null && motion.grounded && behavior != null) {
                    CreatureAction action = behavior.currentAction();
                    if (action == CreatureAction.CHASE) {
                        target = groundMovement.approachChase(motion.velocity.x - motion.inertia.x,
                                target, walkSpeed, deltaTime);
                    } else if (action == CreatureAction.PATROL || action == CreatureAction.FOLLOW
                            || action == CreatureAction.THINK) {
                        target = groundMovement.approach(motion.velocity.x - motion.inertia.x,
                                target, walkSpeed, deltaTime);
                    }
                }
                motion.setMovementX(target);
            }
        }
    }
}
