package com.aramirezochoa.nyamnyam.screen.game.run.creatures;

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

import java.util.ArrayList;
import java.util.List;

import static com.aramirezochoa.nyamnyam.Constant.GAME_MAX_LAG;
import static com.aramirezochoa.nyamnyam.Constant.TILE_SIZE;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.BOOF_CONTACT_DAMAGE_HALVES;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.BOOF_GAP_JUMP_SPEED;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.BOOF_GAP_JUMP_X_FACTOR;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.BOOF_MAX_GAP_TILES;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.BOOF_MAX_RISE_TILES;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.BOOF_PAUSE_SECONDS;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.BOOF_RISE_APEX_TILES;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.BOOF_WALK_MAX_SECONDS;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.BOOF_WALK_MIN_SECONDS;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.ROOM_RUNTIME_GRAVITY;

/** Coordinates Boof's patrol and its body contact attack. */
final class BoofBrain implements CreatureBrain {
    private static final float RISE_APEX = BOOF_RISE_APEX_TILES * TILE_SIZE;
    private static final float RISE_JUMP_SPEED = (float) Math.sqrt(2 * ROOM_RUNTIME_GRAVITY * RISE_APEX);

    private final SupportedAdvanceState patrol = new SupportedAdvanceState(CreatureAction.PATROL, 1);
    private final ForwardJumpState hop = new ForwardJumpState(BOOF_GAP_JUMP_SPEED);
    private final RuntimeAttackBox body = RuntimeAttackBox.body();
    private final RuntimeAttackComponent attack;
    private final List<AiQueries.PlatformRise> rises = new ArrayList<>();
    private boolean contactActive;
    private float hopXFactor;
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
            actor.getIntentComponent().getIntent().horizontal *= hopXFactor;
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
            float speed = actor.getComponent(RuntimeCreatureComponent.class).getWalkSpeed();
            float riseSpeed = findRiseSpeed(actor, intent.facing, speed);
            if (riseSpeed > 0) {
                startHop(actor, states, riseSpeed, 1f);
                return;
            }
            if (states.update(actor, dt) != ActorStateSignal.COMPLETE) return;
            if (!AiQueries.hasWallAhead(actor, intent.facing, speed * dt) && canCrossGap(actor, intent.facing, speed)) {
                startHop(actor, states, BOOF_GAP_JUMP_SPEED, BOOF_GAP_JUMP_X_FACTOR);
                return;
            }
        }
        intent.facing = intent.facing.flip();
        pauseRemaining = BOOF_PAUSE_SECONDS;
    }

    private void startHop(RuntimeActor actor, ActorStateMachine<RuntimeActor, CreatureAction> states,
                          float jumpSpeed, float horizontalFactor) {
        if (states.transitionTo(hop.key(), actor)) {
            actor.getMotion().velocity.y = jumpSpeed;
            hopXFactor = horizontalFactor;
        }
    }

    private float findRiseSpeed(RuntimeActor actor, DirectionType direction, float speed) {
        float halfWidth = actor.getCollision().bounds.width / 2;
        int sign = direction == DirectionType.RIGHT ? 1 : -1;
        float velocity = sign * speed + actor.getMotion().inertia.x;
        if (velocity * sign <= 0) return 0;

        float farX = velocity * (landingTime(RISE_JUMP_SPEED, 0) + GAME_MAX_LAG);
        AiQueries.findPlatformRises(actor, Math.min(0, farX), Math.max(0, farX), rises);

        for (AiQueries.PlatformRise rise : rises) {
            float height = rise.height();
            if (height > BOOF_MAX_RISE_TILES * TILE_SIZE) continue;

            float landing = velocity * (landingTime(RISE_JUMP_SPEED, height) + GAME_MAX_LAG);
            // Account for gravity applied before each movement step.
            float earlySpeed = RISE_JUMP_SPEED - ROOM_RUNTIME_GRAVITY * GAME_MAX_LAG / 2;
            float earliestLanding = velocity * landingTime(earlySpeed, height);
            if (hasHalfSupport(rise, earliestLanding, halfWidth)
                    && hasHalfSupport(rise, landing, halfWidth)
                    && AiQueries.hasJumpClearance(actor, landing, RISE_APEX)) {
                return RISE_JUMP_SPEED;
            }
        }
        return 0;
    }

    private boolean hasHalfSupport(AiQueries.PlatformRise rise, float center, float halfWidth) {
        return Math.min(rise.targetRight(), center + halfWidth)
                - Math.max(rise.targetLeft(), center - halfWidth) >= halfWidth;
    }

    private float landingTime(float jumpSpeed, float height) {
        float discriminant = jumpSpeed * jumpSpeed - 2 * ROOM_RUNTIME_GRAVITY * height;
        return (jumpSpeed + (float) Math.sqrt(discriminant)) / ROOM_RUNTIME_GRAVITY;
    }

    private boolean canCrossGap(RuntimeActor actor, DirectionType direction, float speed) {
        int gap = AiQueries.gapWidthAtSpanEnd(actor, direction);
        if (gap <= 0 || gap > BOOF_MAX_GAP_TILES * TILE_SIZE) return false;

        int sign = direction == DirectionType.RIGHT ? 1 : -1;
        float velocity = sign * speed * BOOF_GAP_JUMP_X_FACTOR + actor.getMotion().inertia.x;
        float landing = AiQueries.projectLandingX(0, velocity, BOOF_GAP_JUMP_SPEED);
        if (landing * sign <= gap) return false;

        // Gravity is applied before movement, so physics can land up to one tick earlier than the projection.
        float earliestLanding = landing - velocity * GAME_MAX_LAG;
        return AiQueries.hasLandingSupport(actor, Math.min(earliestLanding, landing),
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
