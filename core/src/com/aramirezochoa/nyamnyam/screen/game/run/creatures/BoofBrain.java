package com.aramirezochoa.nyamnyam.screen.game.run.creatures;

import com.aramirezochoa.nyamnyam.screen.game.room.terrain.RoomPlatformMap.Span;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorStateMachine;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorStateSignal;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.DirectionType;
import com.aramirezochoa.nyamnyam.screen.game.run.ai.AiMovementProjection;
import com.aramirezochoa.nyamnyam.screen.game.run.ai.AiQueries;
import com.aramirezochoa.nyamnyam.screen.game.run.ai.AiTerrainQueries;
import com.aramirezochoa.nyamnyam.screen.game.run.ai.SenseDirection;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeActor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.CombatShape;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeAttackComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeExecutionContext;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeIntent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimePlayerComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeVisionDebugComponent;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;

import static com.aramirezochoa.nyamnyam.Constant.COLLISION_EPSILON;
import static com.aramirezochoa.nyamnyam.Constant.GAME_MAX_LAG;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.BOOF_ABANDON_CHASE_CHANCE;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.BOOF_CONTACT_DAMAGE_HALVES;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.BOOF_GAP_JUMP_SPEED;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.BOOF_GAP_JUMP_X_FACTOR;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.BOOF_MAX_GAP_TILES;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.BOOF_MAX_RISE_TILES;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.BOOF_RISE_APEX_MARGIN_TILES;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.BOOF_WALK_MAX_SECONDS;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.BOOF_WALK_MIN_SECONDS;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.BOOF_GAP_JUMP_CHANCE;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.BOOF_RISE_CHANCE;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.BOOF_DROP_CHANCE;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.CREATURE_INSTINCT_CHANCE_ADJUSTMENT;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.ROOM_RUNTIME_GRAVITY;

/** Coordinates Boof's patrol and its body contact attack. */
final class BoofBrain implements CreatureBrain {
    private final SupportedAdvanceState patrol = new SupportedAdvanceState(CreatureAction.PATROL, 1);
    private final SupportedAdvanceState chase = new SupportedAdvanceState(CreatureAction.CHASE, 1);
    private final ThinkState think = new ThinkState(this::planPatrol);
    private final DropState drop = new DropState();
    private final HopState hop = new HopState(BOOF_GAP_JUMP_SPEED, BOOF_GAP_JUMP_X_FACTOR);
    private final CombatShape body = CombatShape.body();
    private final RuntimeAttackComponent attack;
    private boolean contactActive;
    private CreatureAction plannedMove;
    private DirectionType plannedFacing;
    private boolean playerWasBehind;
    private float walkRemaining;
    private float lastSeenX = Float.NaN;

    BoofBrain(RuntimeAttackComponent attack) {
        this.attack = attack;
    }

    @Override public void init(RuntimeActor actor, ActorStateMachine<RuntimeActor, CreatureAction> states) {
        states.register(patrol.key(), patrol);
        states.register(think.key(), think);
        states.register(chase.key(), chase);
        states.register(hop.key(), hop);
        states.register(drop.key(), drop);
        states.onEnd(drop.key(), patrol.key());
        states.onExit(patrol.key(), owner -> closeContact());
        states.onExit(hop.key(), owner -> closeContact());
        states.onExit(drop.key(), owner -> closeContact());
        resetWalk();
    }

    @Override public void update(RuntimeActor actor, ActorStateMachine<RuntimeActor, CreatureAction> states,
                                 float deltaTime) {
        RuntimeIntent intent = actor.getIntentComponent().getIntent();
        RuntimeVisionDebugComponent vision = actor.getComponent(RuntimeVisionDebugComponent.class);
        boolean visible = false;
        if (actor.getMotion().grounded
                && (states.is(patrol.key()) || states.is(think.key()) || states.is(chase.key()))) {
            RuntimeActor player = AiQueries.findPlayer();
            visible = player != null && AiQueries.canSee(actor, player, intent.facing,
                    vision.getField(), vision.getEyeHeightFraction());
            if (visible) {
                playerWasBehind = false;
                lastSeenX = centerX(player);
                if (states.transitionTo(chase.key(), actor)) plannedMove = null;
            } else if (states.is(chase.key()) && shouldAbandonChase(actor, player, intent.facing)) {
                states.transitionTo(think.key(), actor);
            }
        }

        if (states.is(patrol.key())) {
            lastSeenX = Float.NaN;
            patrol(actor, states, deltaTime);
        } else if (states.is(chase.key())) {
            chase(actor, states, deltaTime, visible);
        } else if (states.update(actor, deltaTime) == ActorStateSignal.COMPLETE) {
            if (states.is(hop.key())) {
                states.transitionTo(Float.isNaN(lastSeenX) ? patrol.key() : chase.key(), actor);
            } else if (states.is(think.key())) {
                intent.facing = plannedFacing;
                states.transitionTo(patrol.key(), actor);
                executePlannedMove(actor, states);
            }
        }
        vision.setDirection(intent.facing);
        resolveContact(actor);
    }

    private boolean shouldAbandonChase(RuntimeActor actor, RuntimeActor player, DirectionType facing) {
        float offset = player == null ? 0 : centerX(player) - centerX(actor);
        boolean behind = facing == DirectionType.RIGHT ? offset < -COLLISION_EPSILON : offset > COLLISION_EPSILON;
        boolean justMovedBehind = behind && !playerWasBehind;
        playerWasBehind = behind;
        float stayChance = AiQueries.sense(actor, SenseDirection.horizontal(facing.flip()),
                1f - BOOF_ABANDON_CHASE_CHANCE);
        return justMovedBehind && MathUtils.random() >= stayChance;
    }

    private void chase(RuntimeActor actor, ActorStateMachine<RuntimeActor, CreatureAction> states,
                       float dt, boolean visible) {
        if (!actor.getMotion().grounded) return;
        float offset = lastSeenX - centerX(actor);
        if (Math.abs(offset) <= COLLISION_EPSILON) {
            if (!visible) states.transitionTo(think.key(), actor);
            return;
        }

        RuntimeIntent intent = actor.getIntentComponent().getIntent();
        intent.facing = offset > 0 ? DirectionType.RIGHT : DirectionType.LEFT;
        float speed = actor.getComponent(RuntimeCreatureComponent.class).getWalkSpeed();
        float step = speed * dt;
        // Limit the final step to the remembered point, including its support check.
        float travel = Math.min(Math.abs(offset), step);
        if (travel == 0) return;
        if (states.update(actor, travel / speed) != ActorStateSignal.COMPLETE) {
            intent.horizontal *= travel / step;
            return;
        }
        if (!AiTerrainQueries.hasWallAhead(actor, intent.facing, travel)
                && canCrossGap(actor, intent.facing, speed, 3)) {
            states.transitionTo(hop.key(), actor);
        } else if (!visible) {
            states.transitionTo(think.key(), actor);
        }
    }

    private float centerX(RuntimeActor actor) {
        Rectangle bounds = actor.getCollision().bounds;
        return bounds.x + bounds.width / 2;
    }

    private void patrol(RuntimeActor actor, ActorStateMachine<RuntimeActor, CreatureAction> states, float dt) {
        ActorStateSignal signal = states.update(actor, dt);
        if (!actor.getMotion().grounded) return;
        walkRemaining -= dt;
        if (walkRemaining > 0) {
            if (signal != ActorStateSignal.COMPLETE) return;
            RuntimeIntent intent = actor.getIntentComponent().getIntent();
            float speed = actor.getComponent(RuntimeCreatureComponent.class).getWalkSpeed();
            if (!AiTerrainQueries.hasWallAhead(actor, intent.facing, speed * dt)
                    && canCrossGap(actor, intent.facing, speed, BOOF_MAX_GAP_TILES)
                    && MathUtils.random() < BOOF_GAP_JUMP_CHANCE
                            + AiQueries.sense(actor, SenseDirection.horizontal(intent.facing),
                                    CREATURE_INSTINCT_CHANCE_ADJUSTMENT)) {
                intent.horizontal = 0;
                states.transitionTo(hop.key(), actor);
                return;
            }
        }
        actor.getIntentComponent().getIntent().horizontal = 0;
        states.transitionTo(think.key(), actor);
    }

    private void planPatrol(RuntimeActor actor) {
        lastSeenX = Float.NaN;
        playerWasBehind = false;
        resetWalk();
        RuntimeActor player = AiQueries.findPlayer();
        float rightChance = 0.5f;
        float height = 0;
        if (player != null) {
            Rectangle body = actor.getCollision().bounds;
            Rectangle target = player.getCollision().bounds;
            rightChance += 0.05f * Math.signum((target.x + target.width / 2) - (body.x + body.width / 2));
            height = target.y - body.y;
        }
        plannedFacing = MathUtils.random() < rightChance ? DirectionType.RIGHT : DirectionType.LEFT;
        if (height < 0) {
            plannedMove = planDrop(actor, BOOF_DROP_CHANCE + 0.05f);
            if (plannedMove == null) plannedMove = planRise(actor, BOOF_RISE_CHANCE);
        } else {
            plannedMove = planRise(actor, BOOF_RISE_CHANCE + (height > 0 ? 0.05f : 0));
            if (plannedMove == null) plannedMove = planDrop(actor, BOOF_DROP_CHANCE);
        }
    }

    private CreatureAction planRise(RuntimeActor actor, float chance) {
        if (findRise(actor) == null) return null;
        float instinct = AiQueries.sense(actor, SenseDirection.UP, CREATURE_INSTINCT_CHANCE_ADJUSTMENT);
        return MathUtils.random() < chance + instinct ? hop.key() : null;
    }

    private CreatureAction planDrop(RuntimeActor actor, float chance) {
        if (AiTerrainQueries.findPlatformDrop(actor, 0.5f) == null) return null;
        float instinct = AiQueries.sense(actor, SenseDirection.DOWN, CREATURE_INSTINCT_CHANCE_ADJUSTMENT);
        return MathUtils.random() < chance + instinct ? drop.key() : null;
    }

    private void executePlannedMove(RuntimeActor actor, ActorStateMachine<RuntimeActor, CreatureAction> states) {
        CreatureAction move = plannedMove;
        plannedMove = null;
        if (actor.getMotion().inertia.x != 0) return;
        if (move == hop.key()) {
            Span rise = findRise(actor);
            if (rise == null) return;
            float apex = rise.footY() - actor.getCollision().bounds.y + BOOF_RISE_APEX_MARGIN_TILES;
            hop.startVerticalJump(states, actor, (float) Math.sqrt(2 * ROOM_RUNTIME_GRAVITY * apex));
        } else if (move == drop.key() && AiTerrainQueries.findPlatformDrop(actor, 0.5f) != null) {
            states.transitionTo(drop.key(), actor);
        }
    }

    private Span findRise(RuntimeActor actor) {
        return AiTerrainQueries.findPlatformRise(actor, BOOF_MAX_RISE_TILES, BOOF_RISE_APEX_MARGIN_TILES, 0.5f);
    }

    private boolean canCrossGap(RuntimeActor actor, DirectionType direction, float speed, int maxGap) {
        int gap = AiTerrainQueries.gapWidthAtSpanEnd(actor, direction);
        if (gap <= 0 || gap > maxGap) return false;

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
