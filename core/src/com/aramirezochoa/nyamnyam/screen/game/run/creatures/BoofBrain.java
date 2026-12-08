package com.aramirezochoa.nyamnyam.screen.game.run.creatures;

import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorStateMachine;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorStateSignal;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.DirectionType;
import com.aramirezochoa.nyamnyam.screen.game.run.ai.AiMovementProjection;
import com.aramirezochoa.nyamnyam.screen.game.run.ai.AiTerrainQueries;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeActor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeAttackBox;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeAttackComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeExecutionContext;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeIntent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimePlayerComponent;
import com.badlogic.gdx.math.MathUtils;

import java.util.ArrayList;
import java.util.List;

import static com.aramirezochoa.nyamnyam.Constant.COLLISION_EPSILON;
import static com.aramirezochoa.nyamnyam.Constant.GAME_MAX_LAG;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.BOOF_CONTACT_DAMAGE_HALVES;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.BOOF_GAP_JUMP_SPEED;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.BOOF_GAP_JUMP_X_FACTOR;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.BOOF_MAX_GAP_TILES;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.BOOF_MAX_RISE_TILES;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.BOOF_PAUSE_SECONDS;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.BOOF_RISE_APEX_MARGIN_TILES;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.BOOF_WALK_MAX_SECONDS;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.BOOF_WALK_MIN_SECONDS;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.ROOM_RUNTIME_GRAVITY;

/** Coordinates Boof's patrol and its body contact attack. */
final class BoofBrain implements CreatureBrain {
    private final SupportedAdvanceState patrol = new SupportedAdvanceState(CreatureAction.PATROL, 1);
    private final HopState hop = new HopState(BOOF_GAP_JUMP_SPEED, BOOF_GAP_JUMP_X_FACTOR);
    private final RuntimeAttackBox body = RuntimeAttackBox.body();
    private final RuntimeAttackComponent attack;
    private final List<AiTerrainQueries.PlatformRise> rises = new ArrayList<>();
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
            float riseSpeed = findVerticalJumpSpeed(actor);
            if (riseSpeed > 0 && hop.startVerticalJump(states, actor, riseSpeed)) return;
            if (states.update(actor, dt) != ActorStateSignal.COMPLETE) return;
            float speed = actor.getComponent(RuntimeCreatureComponent.class).getWalkSpeed();
            if (!AiTerrainQueries.hasWallAhead(actor, intent.facing, speed * dt)
                    && canCrossGap(actor, intent.facing, speed)) {
                states.transitionTo(hop.key(), actor);
                return;
            }
        }
        intent.facing = intent.facing.flip();
        pauseRemaining = BOOF_PAUSE_SECONDS;
    }

    private float findVerticalJumpSpeed(RuntimeActor actor) {
        if (actor.getMotion().inertia.x != 0) return 0;
        AiTerrainQueries.findPlatformRises(actor, -COLLISION_EPSILON, COLLISION_EPSILON, rises);
        float halfWidth = actor.getCollision().bounds.width / 2;
        for (AiTerrainQueries.PlatformRise rise : rises) {
            if (rise.height() > BOOF_MAX_RISE_TILES || rise.sourceLeft() > 0 || rise.sourceRight() < 0) continue;
            float supportWidth = Math.min(halfWidth, rise.targetRight()) - Math.max(-halfWidth, rise.targetLeft());
            if (supportWidth < halfWidth) continue;

            float apexHeight = rise.height() + BOOF_RISE_APEX_MARGIN_TILES;
            if (AiTerrainQueries.hasJumpClearance(actor, 0, apexHeight)) {
                return (float) Math.sqrt(2 * ROOM_RUNTIME_GRAVITY * apexHeight);
            }
        }
        return 0;
    }

    private boolean canCrossGap(RuntimeActor actor, DirectionType direction, float speed) {
        int gap = AiTerrainQueries.gapWidthAtSpanEnd(actor, direction);
        if (gap <= 0 || gap > BOOF_MAX_GAP_TILES) return false;

        int sign = direction == DirectionType.RIGHT ? 1 : -1;
        float velocity = sign * speed * BOOF_GAP_JUMP_X_FACTOR + actor.getMotion().inertia.x;
        float landing = AiMovementProjection.projectLandingX(0, velocity, BOOF_GAP_JUMP_SPEED, ROOM_RUNTIME_GRAVITY);
        if (landing * sign <= gap) return false;

        // Gravity is applied before movement, so physics can land up to one tick earlier than the projection.
        float earliestLanding = landing - velocity * GAME_MAX_LAG;
        return AiTerrainQueries.hasLandingSupport(actor, Math.min(earliestLanding, landing),
                Math.max(earliestLanding, landing), 0.5f);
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
