package com.aramirezochoa.nyamnyam.screen.game.run.creatures;

import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorBehaviorState;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorStateSignal;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeActor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeCombatComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeEffectFactory;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeExecutionContext;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.*;

/** Detonates Walker X and requests its defeat when entered. */
final class WalkerExplosionState implements ActorBehaviorState<RuntimeActor, CreatureAction> {
    @Override public void enter(RuntimeActor actor) {
        actor.getIntentComponent().getIntent().horizontal = 0;
        float radius = WALKER_BURST_RADIUS_TILES * RuntimeExecutionContext.currentTerrain().getTileSize();
        RuntimeEffectFactory.detonate(actor, radius, BASIC_ENEMY_DAMAGE_HALVES, WALKER_BURST_VISUAL_SECONDS);
        actor.getComponent(RuntimeCombatComponent.class).requestDefeat(actor);
    }

    @Override public ActorStateSignal update(float deltaTime) { return ActorStateSignal.NONE; }
    @Override public CreatureAction key() { return CreatureAction.EXPLODE; }
    @Override public int movementSign() { return 0; }
}
