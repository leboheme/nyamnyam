package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.aramirezochoa.nyamnyam.screen.game.core.CollisionWorld;
import com.aramirezochoa.nyamnyam.screen.game.core.TerrainQueries;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.avatar.types.DirectionType;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorBehaviorState;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorController;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorStateMachine;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorStateSignal;
import com.aramirezochoa.nyamnyam.screen.game.run.creature.CreatureAction;
import com.badlogic.gdx.math.MathUtils;

/** Walker decisions composed over shared runtime motion and read-only terrain queries. */
public final class RuntimeWalkerController implements ActorController<RuntimeActor> {
    private final ActorStateMachine<RuntimeActor, CreatureAction> states =
            new ActorStateMachine<RuntimeActor, CreatureAction>();
    private RuntimeActor actor;
    private RuntimeIntent intent;
    private DirectionType facing = DirectionType.RIGHT;
    private final CollisionWorld terrain;

    public RuntimeWalkerController(CollisionWorld terrain) {
        this.terrain = terrain;
    }

    @Override public void init(RuntimeActor actor) {
        this.actor = actor;
        RuntimeIntentComponent component = actor.getIntentComponent();
        if (component == null) component = actor.addComponent(new RuntimeIntentComponent());
        intent = component.getIntent();
        registerStates();
    }

    @Override public void update(float deltaTime) {
        ActorStateSignal signal = states.update(actor, deltaTime);
        if (signal == ActorStateSignal.COMPLETE) chooseNext();
        intent.horizontal = states.movementSign() * (facing == DirectionType.RIGHT ? 1 : -1);
        intent.facing = facing;
        RuntimeVisionDebugComponent vision = actor.getComponent(RuntimeVisionDebugComponent.class);
        if (vision != null) vision.setDirection(states.is(CreatureAction.RETREAT) ? facing.flip() : facing);
    }

    public CreatureAction getAction() {
        CreatureAction action = states.currentKey();
        return action == null ? CreatureAction.REST : action;
    }

    private void registerStates() {
        states.register(CreatureAction.ADVANCE, new TimedState(CreatureAction.ADVANCE, 1, 0.6f, 1.4f));
        states.register(CreatureAction.OBSERVE, new TimedState(CreatureAction.OBSERVE, 0, 0.8f, 1.8f));
        states.register(CreatureAction.RETREAT, new TimedState(CreatureAction.RETREAT, -1, 0.3f, 0.8f));
        states.register(CreatureAction.REST, new TimedState(CreatureAction.REST, 0, 0.4f, 1.2f));
        states.onEnd(CreatureAction.ADVANCE, CreatureAction.OBSERVE);
        states.onEnd(CreatureAction.RETREAT, CreatureAction.OBSERVE);
        states.onEnd(CreatureAction.OBSERVE, CreatureAction.REST);
        states.onEnd(CreatureAction.REST, CreatureAction.ADVANCE);
        states.start(CreatureAction.OBSERVE, actor);
    }

    private void chooseNext() {
        if (states.is(CreatureAction.OBSERVE)) {
            if (MathUtils.randomBoolean(0.35f)) facing = facing.flip();
            if (MathUtils.randomBoolean(0.3f)) states.restart(CreatureAction.OBSERVE, actor);
        }
    }

    private final class TimedState implements ActorBehaviorState<RuntimeActor, CreatureAction> {
        private final CreatureAction action;
        private final int movementSign;
        private final float minSeconds, maxSeconds;
        private float remaining;
        private RuntimeActor activeActor;

        private TimedState(CreatureAction action, int movementSign, float minSeconds, float maxSeconds) {
            this.action = action;
            this.movementSign = movementSign;
            this.minSeconds = minSeconds;
            this.maxSeconds = maxSeconds;
        }

        @Override public void enter(RuntimeActor actor) {
            activeActor = actor;
            remaining = MathUtils.random(minSeconds, maxSeconds);
        }

        @Override public ActorStateSignal update(float deltaTime) {
            if (!activeActor.getMotion().grounded) return ActorStateSignal.NONE;
            if (movementSign != 0) {
                DirectionType direction = movementSign > 0 ? facing : facing.flip();
                float step = activeActor.getComponent(RuntimeCreatureComponent.class)
                        .getType().getWalkSpeed() * deltaTime;
                if (TerrainQueries.hasWallAhead(terrain, activeActor.getCollision().bounds, direction, step)
                        || !TerrainQueries.hasGroundAhead(terrain, activeActor.getCollision().bounds,
                                direction, step, 0)) {
                    facing = direction.flip();
                    return ActorStateSignal.COMPLETE;
                }
            }
            remaining -= deltaTime;
            return remaining <= 0 ? ActorStateSignal.COMPLETE : ActorStateSignal.NONE;
        }

        @Override public CreatureAction key() { return action; }
        @Override public int movementSign() { return movementSign; }
    }
}
