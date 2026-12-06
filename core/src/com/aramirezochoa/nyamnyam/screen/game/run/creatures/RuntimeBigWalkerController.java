package com.aramirezochoa.nyamnyam.screen.game.run.creatures;

import com.aramirezochoa.nyamnyam.screen.game.room.CollisionWorld;
import com.aramirezochoa.nyamnyam.screen.game.room.TerrainQueries;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorController;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorStateMachine;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.DirectionType;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeActor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeExecutionContext;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeIntent;
import com.badlogic.gdx.math.Rectangle;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.*;

/** Coordinates BigWalker's slow patrol and panic reaction. */
final class RuntimeBigWalkerController implements ActorController<RuntimeActor> {
    private final DirectionType initialFacing;
    private RuntimeActor actor;
    private ActorStateMachine<RuntimeActor, CreatureAction> states;

    RuntimeBigWalkerController(DirectionType initialFacing) {
        this.initialFacing = initialFacing;
    }

    @Override public void init(RuntimeActor actor) {
        this.actor = actor;
        actor.getIntentComponent().getIntent().facing = initialFacing;
        states = CreatureStateMachineFactory.create(actor, CreatureAction.PATROL, CreatureAction.STAMPEDE,
                this::registerStates, this);
        states.onEnd(CreatureAction.STUNNED, CreatureAction.REST);
    }

    private void registerStates(ActorStateMachine<RuntimeActor, CreatureAction> states) {
        states.register(CreatureAction.PATROL, new MovementState<>(CreatureAction.PATROL, 1,
                BIG_WALKER_MOVE_MIN_SECONDS, BIG_WALKER_MOVE_MAX_SECONDS));
        states.register(CreatureAction.REST, new MovementState<>(CreatureAction.REST, 0,
                BIG_WALKER_REST_MIN_SECONDS, BIG_WALKER_REST_MAX_SECONDS));
        states.register(CreatureAction.TURN_PAUSE, new MovementState<>(CreatureAction.TURN_PAUSE, 0,
                BIG_WALKER_TURN_PAUSE_SECONDS, BIG_WALKER_TURN_PAUSE_SECONDS));
        states.register(CreatureAction.STAMPEDE, new BigWalkerStampedeState());
        states.register(CreatureAction.STAMPEDE_RECOVERY, new MovementState<>(CreatureAction.STAMPEDE_RECOVERY, 0,
                BIG_WALKER_RECOVERY_SECONDS, BIG_WALKER_RECOVERY_SECONDS));
        states.onEnd(CreatureAction.PATROL, CreatureAction.REST);
        states.onEnd(CreatureAction.REST, CreatureAction.PATROL);
        states.onEnd(CreatureAction.TURN_PAUSE, CreatureAction.PATROL);
        states.onEnd(CreatureAction.STAMPEDE, CreatureAction.STAMPEDE_RECOVERY);
        states.onEnd(CreatureAction.STAMPEDE_RECOVERY, CreatureAction.PATROL);
    }

    @Override public void update(float deltaTime) {
        RuntimeIntent intent = actor.getIntentComponent().getIntent();
        intent.horizontal = 0;
        states.update(actor, deltaTime);
        if (!states.is(CreatureAction.PATROL) || !actor.getMotion().grounded) return;

        DirectionType facing = intent.facing;
        float step = actor.getComponent(RuntimeCreatureComponent.class).getWalkSpeed() * deltaTime;
        if (groundMovementBlocked(actor, facing, step)) {
            intent.facing = facing.flip();
            states.transitionTo(CreatureAction.TURN_PAUSE, actor);
        } else {
            intent.horizontal = facing == DirectionType.RIGHT ? 1 : -1;
        }
    }

    boolean isPreparingStampede() { return states.is(CreatureAction.HURT); }

    static boolean groundMovementBlocked(RuntimeActor actor, DirectionType direction, float step) {
        CollisionWorld terrain = RuntimeExecutionContext.currentTerrain();
        Rectangle body = actor.getCollision().bounds;
        return TerrainQueries.hasWallAhead(terrain, body, direction, step)
                || !TerrainQueries.hasGroundAhead(terrain, body, direction, step, 0);
    }
}
