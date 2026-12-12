package com.aramirezochoa.nyamnyam.screen.game.run.creatures;

import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorStateMachine;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorStateSignal;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.DirectionType;
import com.aramirezochoa.nyamnyam.screen.game.run.ai.AiQueries;
import com.aramirezochoa.nyamnyam.screen.game.run.ai.SenseDirection;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Actor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.CombatShape;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Intent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.VisionDebugComponent;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.*;

final class HopperBrain implements CreatureBrain {
    private final SupportedAdvanceState patrol = new SupportedAdvanceState(CreatureAction.PATROL, 1);
    private final SupportedAdvanceState follow = new SupportedAdvanceState(CreatureAction.FOLLOW, 1);
    private final ForwardJumpState hop = new ForwardJumpState(HOPPER_PATROL_JUMP_SPEED);
    private final WaitState windup = new WaitState(CreatureAction.BITE_WARNING, HOPPER_ATTACK_WINDUP_SECONDS);
    private final WaitState recovery = new WaitState(CreatureAction.RECOVER, HOPPER_ATTACK_RECOVERY_SECONDS);
    private final BiteChargeState charge = new BiteChargeState(
            new ChargeState(HOPPER_CHARGE_SPEED_FACTOR, HOPPER_CHARGE_SECONDS, false),
            CombatShape.relativeRectangle(new Rectangle(0.5f, 0, 0.65f, 1), 0));

    @Override
    public void init(Actor actor, ActorStateMachine<Actor, CreatureAction> states) {
        states.register(patrol.key(), patrol);
        states.register(follow.key(), follow);
        states.register(hop.key(), hop);
        states.register(windup.key(), windup);
        states.register(charge.key(), charge);
        states.onEnd(hop.key(), patrol.key());
        states.onEnd(windup.key(), charge.key());
        states.register(recovery.key(), recovery);
        states.onEnd(charge.key(), recovery.key());
        states.onEnd(recovery.key(), patrol.key());
    }

    @Override
    public void update(Actor actor, ActorStateMachine<Actor, CreatureAction> states, float dt) {
        VisionDebugComponent vision = actor.getComponent(VisionDebugComponent.class);
        if (actor.getMotion().grounded && (states.is(patrol.key()) || states.is(follow.key()))) {
            advance(actor, states, vision, dt);
        } else {
            states.update(actor, dt);
        }
        vision.setDirection(actor.getIntentComponent().getIntent().facing);
    }

    @Override
    public boolean onHit(Actor actor, ActorStateMachine<Actor, CreatureAction> states, Actor source) {
        return states.is(recovery.key());
    }

    private void advance(Actor actor, ActorStateMachine<Actor, CreatureAction> states,
                         VisionDebugComponent vision, float dt) {
        Intent intent = actor.getIntentComponent().getIntent();
        boolean visible = AiQueries.canSeePlayer(actor, intent.facing,
                vision.getField(), vision.getEyeHeightFraction());
        if (visible) {
            float gap = AiQueries.platformBodyGapToPlayer(actor);
            if (gap >= 0 && gap < HOPPER_ATTACK_RANGE_TILES) {
                states.transitionTo(windup.key(), actor);
                return;
            }
        }
        states.transitionTo(visible ? follow.key() : patrol.key(), actor);
        if (states.update(actor, dt) != ActorStateSignal.COMPLETE) return;

        float speed = actor.getComponent(CreatureComponent.class).getWalkSpeed();
        if (AiQueries.hasWallAhead(actor, intent.facing, speed * dt)) {
            if (visible) return;
        } else if (AiQueries.gapWidthAtSpanEnd(actor, intent.facing) == 1
                && shouldHop(actor, visible, intent.facing, speed)) {
            states.transitionTo(hop.key(), actor);
            return;
        }
        intent.facing = intent.facing.flip();
        states.transitionTo(patrol.key(), actor);
    }

    private boolean shouldHop(Actor actor, boolean visible, DirectionType direction, float speed) {
        int sign = direction == DirectionType.RIGHT ? 1 : -1;
        Rectangle body = actor.getCollision().bounds;
        float halfWidth = body.width / 2;
        float center = body.x + halfWidth;
        float landing = AiQueries.projectLandingX(center, sign * speed + actor.getMotion().inertia.x,
                HOPPER_PATROL_JUMP_SPEED, ROOM_RUNTIME_GRAVITY);
        // Keep the projected feet beyond the takeoff feet before looking for support.
        if ((landing - center) * sign <= body.width
                || !AiQueries.hasSupportAt(landing - halfWidth, landing + halfWidth, body.y)) return false;

        float chance = HOPPER_PATROL_JUMP_CHANCE + (visible ? HOPPER_VISIBLE_JUMP_CHANCE_BONUS : 0f)
                + AiQueries.sense(actor, SenseDirection.horizontal(direction), CREATURE_INSTINCT_CHANCE_ADJUSTMENT);
        return MathUtils.random() < chance;
    }
}
