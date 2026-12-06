package com.aramirezochoa.nyamnyam.screen.game.run.creatures;

import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorBehaviorState;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorStateSignal;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeActor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeCombatComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeExplosion;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.Array;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.*;

/** Runs Walker's warning delay, then emits a single burst and defeats Walker. */
final class WalkerBurstDelayState implements ActorBehaviorState<RuntimeActor, CreatureAction> {
    private final float burstRadius;
    private final Array<? extends TextureRegion> frames;
    private RuntimeActor actor;
    private float remaining;
    private boolean fired;

    WalkerBurstDelayState(float tileSize, Array<? extends TextureRegion> frames) {
        burstRadius = WALKER_BURST_RADIUS_TILES * tileSize;
        this.frames = frames;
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
            Rectangle body = actor.getCollision().bounds;
            RuntimeExplosion.detonate(actor, body.x + body.width / 2, body.y + body.height / 2,
                    burstRadius, BASIC_ENEMY_DAMAGE_HALVES, WALKER_BURST_VISUAL_SECONDS, frames);
            actor.getComponent(RuntimeCombatComponent.class).requestDefeat(actor);
        }
        return ActorStateSignal.NONE;
    }

    @Override public CreatureAction key() { return CreatureAction.BURST_DELAY; }
    @Override public int movementSign() { return 0; }
    @Override public int priority() { return 100; }
    @Override public boolean canBeInterruptedBy(int priority) { return priority >= CreatureReactionState.HURT_PRIORITY; }
}
