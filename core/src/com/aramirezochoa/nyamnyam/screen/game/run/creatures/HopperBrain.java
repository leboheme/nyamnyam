package com.aramirezochoa.nyamnyam.screen.game.run.creatures;

import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorStateMachine;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorStateSignal;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.DirectionType;
import com.aramirezochoa.nyamnyam.screen.game.run.ai.AiMovementProjection;
import com.aramirezochoa.nyamnyam.screen.game.run.ai.AiQueries;
import com.aramirezochoa.nyamnyam.screen.game.run.ai.AiTerrainQueries;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeActor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeAttackBox;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeIntent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeVisionDebugComponent;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.*;

final class HopperBrain implements CreatureBrain {
    private final SupportedAdvanceState patrol = new SupportedAdvanceState(CreatureAction.PATROL, 1);
    private final SupportedAdvanceState follow = new SupportedAdvanceState(CreatureAction.FOLLOW, 1);
    private final ForwardJumpState hop = new ForwardJumpState(HOPPER_PATROL_JUMP_SPEED);
    private final WaitState windup = new WaitState(CreatureAction.BITE_WARNING, HOPPER_ATTACK_WINDUP_SECONDS);
    private final BiteChargeState charge = new BiteChargeState(
            new ChargeState(HOPPER_CHARGE_SPEED_FACTOR, HOPPER_CHARGE_SECONDS, false),
            RuntimeAttackBox.againstHurtboxes(new Rectangle(0.5f, 0, 0.65f, 1), 0));

    @Override
    public void init(RuntimeActor actor, ActorStateMachine<RuntimeActor, CreatureAction> states) {
        states.register(patrol.key(), patrol);
        states.register(follow.key(), follow);
        states.register(hop.key(), hop);
        states.register(windup.key(), windup);
        states.register(charge.key(), charge);
        states.onEnd(hop.key(), patrol.key());
        states.onEnd(windup.key(), charge.key());
        states.onEnd(charge.key(), patrol.key());
    }

    @Override
    public void update(RuntimeActor actor, ActorStateMachine<RuntimeActor, CreatureAction> states, float dt) {
        RuntimeVisionDebugComponent vision = actor.getComponent(RuntimeVisionDebugComponent.class);
        if (actor.getMotion().grounded && (states.is(patrol.key()) || states.is(follow.key()))) {
            advance(actor, states, vision, dt);
        } else {
            states.update(actor, dt);
        }
        vision.setDirection(actor.getIntentComponent().getIntent().facing);
    }

    private void advance(RuntimeActor actor, ActorStateMachine<RuntimeActor, CreatureAction> states,
                         RuntimeVisionDebugComponent vision, float dt) {
        RuntimeIntent intent = actor.getIntentComponent().getIntent();
        RuntimeActor player = AiQueries.findPlayer();
        boolean visible = player != null && AiQueries.canSee(actor, player, intent.facing,
                vision.getField(), vision.getEyeHeightFraction());
        if (visible) {
            float gap = AiTerrainQueries.platformBodyGap(actor, player);
            if (gap >= 0 && gap < HOPPER_ATTACK_RANGE_TILES) {
                states.transitionTo(windup.key(), actor);
                return;
            }
        }
        states.transitionTo(visible ? follow.key() : patrol.key(), actor);
        if (states.update(actor, dt) != ActorStateSignal.COMPLETE) return;

        float speed = actor.getComponent(RuntimeCreatureComponent.class).getWalkSpeed();
        if (AiTerrainQueries.hasWallAhead(actor, intent.facing, speed * dt)) {
            if (visible) return;
        } else if (AiTerrainQueries.gapWidthAtSpanEnd(actor, intent.facing) == 1
                && shouldHop(actor, player, visible, intent.facing, speed)) {
            states.transitionTo(hop.key(), actor);
            return;
        }
        intent.facing = intent.facing.flip();
        states.transitionTo(patrol.key(), actor);
    }

    private boolean shouldHop(RuntimeActor actor, RuntimeActor player, boolean visible, DirectionType direction,
                              float speed) {
        int sign = direction == DirectionType.RIGHT ? 1 : -1;
        Rectangle body = actor.getCollision().bounds;
        float halfWidth = body.width / 2;
        float center = body.x + halfWidth;
        float landing = AiMovementProjection.projectLandingX(center, sign * speed + actor.getMotion().inertia.x,
                HOPPER_PATROL_JUMP_SPEED, ROOM_RUNTIME_GRAVITY);
        // Keep the projected feet beyond the takeoff feet before looking for support.
        if ((landing - center) * sign <= body.width
                || !AiTerrainQueries.hasSupportAt(landing - halfWidth, landing + halfWidth, body.y)) return false;

        float chance = HOPPER_PATROL_JUMP_CHANCE;
        if (visible) {
            chance = HOPPER_JUMP_TOWARD_VISIBLE_PLAYER_CHANCE;
        } else if (player != null) {
            Rectangle target = player.getCollision().bounds;
            if ((target.x + target.width / 2 - center) * sign > 0) chance = HOPPER_PATROL_JUMP_TOWARD_PLAYER_CHANCE;
        }
        return MathUtils.random() < chance;
    }
}
