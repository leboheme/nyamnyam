package com.aramirezochoa.nyamnyam.screen.game.run.creatures;

import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorBehaviorState;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorStateSignal;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeActor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeCombatComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeCombatSystem;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeWorld;
import com.badlogic.gdx.math.MathUtils;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.*;

/** Runs Walker's warning delay, then emits a single burst and defeats Walker. */
final class WalkerBurstDelayState implements ActorBehaviorState<RuntimeActor, CreatureAction> {
    private final RuntimeCombatSystem combat;
    private final RuntimeWorld world;
    private final float burstRadius;
    private RuntimeActor actor;
    private float remaining;
    private boolean fired;

    WalkerBurstDelayState(RuntimeCombatSystem combat, RuntimeWorld world, float tileSize) {
        this.combat = combat;
        this.world = world;
        burstRadius = WALKER_BURST_RADIUS_TILES * tileSize;
    }

    @Override public void enter(RuntimeActor actor) {
        this.actor = actor;
        remaining = MathUtils.random(WALKER_BURST_DELAY_MIN_SECONDS, WALKER_BURST_DELAY_MAX_SECONDS);
        fired = false;
    }

    @Override public ActorStateSignal update(float deltaTime) {
        remaining -= deltaTime;
        if (remaining <= 0 && !fired) {
            fired = true;
            combat.burst(world, actor, burstRadius);
            actor.getComponent(RuntimeCombatComponent.class).receiveHit(actor);
        }
        return ActorStateSignal.NONE;
    }

    @Override public CreatureAction key() { return CreatureAction.BURST_DELAY; }
    @Override public int movementSign() { return 0; }
    @Override public int priority() { return 100; }
    @Override public boolean canBeInterruptedBy(int priority) { return false; }
}
