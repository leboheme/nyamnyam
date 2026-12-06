package com.aramirezochoa.nyamnyam.screen.game.run.creatures;

import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorBehaviorState;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorStateSignal;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.DirectionType;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeActor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeAttackBox;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeAttackComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeExecutionContext;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeIntent;
import com.badlogic.gdx.math.Rectangle;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.*;

/** Runs in a fixed direction and owns the frontal attack for this stampede. */
final class BigWalkerStampedeState implements ActorBehaviorState<RuntimeActor, CreatureAction> {
    private final RuntimeAttackBox box = RuntimeAttackBox.againstHurtboxes(new Rectangle(0.5f, 0, 0.5f, 1), 0);
    private RuntimeActor actor;
    private RuntimeAttackComponent attack;
    private DirectionType direction;
    private float remaining;

    @Override public void enter(RuntimeActor actor) {
        this.actor = actor;
        direction = actor.getIntentComponent().getIntent().facing;
        remaining = BIG_WALKER_STAMPEDE_SECONDS;
    }

    @Override public ActorStateSignal update(float deltaTime) {
        if (attack != null) RuntimeExecutionContext.currentCombat().resolveAttack(actor, attack);

        float walkSpeed = actor.getComponent(RuntimeCreatureComponent.class).getWalkSpeed();
        float step = walkSpeed * BIG_WALKER_STAMPEDE_SPEED_FACTOR * deltaTime;
        remaining -= deltaTime;
        if (remaining <= 0 || !actor.getMotion().grounded
                || RuntimeBigWalkerController.groundMovementBlocked(actor, direction, step)) {
            return ActorStateSignal.COMPLETE;
        }

        if (attack == null) {
            attack = actor.getComponent(RuntimeAttackComponent.class);
            attack.activate(box, direction, candidate -> true, Integer.MAX_VALUE, BASIC_ENEMY_DAMAGE_HALVES);
            RuntimeExecutionContext.currentCombat().resolveAttack(actor, attack);
        }
        RuntimeIntent intent = actor.getIntentComponent().getIntent();
        intent.horizontal = direction == DirectionType.RIGHT
                ? BIG_WALKER_STAMPEDE_SPEED_FACTOR : -BIG_WALKER_STAMPEDE_SPEED_FACTOR;
        return ActorStateSignal.NONE;
    }

    @Override public void exit() {
        if (attack != null) attack.close();
        attack = null;
        actor = null;
    }

    @Override public int movementSign() { return 1; }

    @Override public CreatureAction key() { return CreatureAction.STAMPEDE; }
}
