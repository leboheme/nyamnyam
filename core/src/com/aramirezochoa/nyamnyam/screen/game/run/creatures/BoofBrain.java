package com.aramirezochoa.nyamnyam.screen.game.run.creatures;

import com.aramirezochoa.nyamnyam.screen.game.room.terrain.RoomPlatformMap;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorStateMachine;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorStateSignal;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.DirectionType;
import com.aramirezochoa.nyamnyam.screen.game.run.ai.AiQueries;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeActor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeAttackBox;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeAttackComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeExecutionContext;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeIntent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimePlayerComponent;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;

import static com.aramirezochoa.nyamnyam.Constant.GAME_MAX_LAG;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.BOOF_CONTACT_DAMAGE_HALVES;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.BOOF_GAP_JUMP_SPEED;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.BOOF_GAP_JUMP_X_FACTOR;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.BOOF_MAX_GAP_TILES;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.BOOF_PAUSE_SECONDS;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.BOOF_WALK_MAX_SECONDS;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.BOOF_WALK_MIN_SECONDS;

/** Coordinates Boof's patrol and its body contact attack. */
final class BoofBrain implements CreatureBrain {
    private final SupportedAdvanceState patrol = new SupportedAdvanceState(CreatureAction.PATROL, 1);
    private final ForwardJumpState hop = new ForwardJumpState(BOOF_GAP_JUMP_SPEED);
    private final RuntimeAttackBox body = RuntimeAttackBox.body();
    private final RuntimeAttackComponent attack;
    private boolean contactActive;
    private float walkRemaining;
    private float pauseRemaining;

    BoofBrain(RuntimeAttackComponent attack) {
        this.attack = attack;
    }

    @Override public void init(RuntimeActor actor, ActorStateMachine<RuntimeActor, CreatureAction> states) {
        states.register(patrol.key(), patrol);
        states.register(hop.key(), hop);
        states.onEnd(hop.key(), patrol.key());
        states.onExit(patrol.key(), owner -> {
            resetWalk();
            closeContact();
        });
        states.onExit(hop.key(), owner -> closeContact());
        resetWalk();
    }

    @Override public void update(RuntimeActor actor, ActorStateMachine<RuntimeActor, CreatureAction> states,
                                 float deltaTime) {
        if (states.is(patrol.key())) {
            if (actor.getMotion().grounded) patrol(actor, states, deltaTime);
        } else {
            states.update(actor, deltaTime);
        }
        if (states.is(hop.key())) {
            actor.getIntentComponent().getIntent().horizontal *= BOOF_GAP_JUMP_X_FACTOR;
        }
        resolveContact(actor);
    }

    private void patrol(RuntimeActor actor, ActorStateMachine<RuntimeActor, CreatureAction> states, float dt) {
        if (pauseRemaining > 0) {
            pauseRemaining -= dt;
            if (pauseRemaining > 0) return;
            resetWalk();
        }

        walkRemaining -= dt;
        RuntimeIntent intent = actor.getIntentComponent().getIntent();
        if (walkRemaining > 0) {
            if (states.update(actor, dt) != ActorStateSignal.COMPLETE) return;

            float speed = actor.getComponent(RuntimeCreatureComponent.class).getWalkSpeed();
            if (!AiQueries.hasWallAhead(actor, intent.facing, speed * dt) && canCrossGap(actor, intent.facing, speed)) {
                states.transitionTo(hop.key(), actor);
                return;
            }
        }
        intent.facing = intent.facing.flip();
        pauseRemaining = BOOF_PAUSE_SECONDS;
    }

    private boolean canCrossGap(RuntimeActor actor, DirectionType direction, float speed) {
        int gap = AiQueries.gapWidthAtSpanEnd(actor, direction);
        int tile = RuntimeExecutionContext.currentTerrain().getTileSize();
        if (gap <= 0 || gap > BOOF_MAX_GAP_TILES * tile) return false;

        Rectangle bounds = actor.getCollision().bounds;
        float center = bounds.x + bounds.width / 2;
        int sign = direction == DirectionType.RIGHT ? 1 : -1;
        float velocity = sign * speed * BOOF_GAP_JUMP_X_FACTOR + actor.getMotion().inertia.x;
        float landing = AiQueries.projectLandingX(center, velocity, BOOF_GAP_JUMP_SPEED);
        RoomPlatformMap.Span support = RuntimeExecutionContext.currentPlatforms()
                .spanAt(RoomPlatformMap.Profile.HEIGHT_32, landing, bounds.y);
        if (support == null || (landing - center) * sign <= gap) return false;

        // Gravity is applied before movement, so physics can land up to one tick earlier than the projection.
        float earliestLanding = landing - velocity * GAME_MAX_LAG;
        float halfWidth = bounds.width / 2;
        return overlapAt(support, earliestLanding, halfWidth) >= halfWidth
                && overlapAt(support, landing, halfWidth) >= halfWidth;
    }

    private float overlapAt(RoomPlatformMap.Span support, float center, float halfWidth) {
        return Math.min(support.right(), center + halfWidth) - Math.max(support.left(), center - halfWidth);
    }

    private void resetWalk() {
        walkRemaining = MathUtils.random(BOOF_WALK_MIN_SECONDS, BOOF_WALK_MAX_SECONDS);
        pauseRemaining = 0;
    }

    private void closeContact() {
        attack.close();
        contactActive = false;
    }

    private void resolveContact(RuntimeActor actor) {
        // A rejected impact also consumes the activation's contact.
        if (!contactActive || attack.contactCount() > 0) {
            attack.activate(body, DirectionType.RIGHT, target -> target.getComponent(RuntimePlayerComponent.class) != null,
                    1, BOOF_CONTACT_DAMAGE_HALVES);
            contactActive = true;
        }
        RuntimeExecutionContext.currentCombat().resolveAttack(actor, attack);
    }
}
