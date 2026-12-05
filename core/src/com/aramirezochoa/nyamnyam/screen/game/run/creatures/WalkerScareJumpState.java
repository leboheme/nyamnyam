package com.aramirezochoa.nyamnyam.screen.game.run.creatures;

import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorBehaviorState;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorStateSignal;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.DirectionType;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeActor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeMotion;
import com.badlogic.gdx.math.Rectangle;

import java.util.function.Consumer;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.WALKER_SCARE_JUMP_SPEED;

/** Gives Walker a short startled hop and waits for physical support. */
final class WalkerScareJumpState implements ActorBehaviorState<RuntimeActor, CreatureAction> {
    private final WalkerObserveState observe;
    private final Consumer<DirectionType> face;
    private RuntimeActor actor;

    WalkerScareJumpState(WalkerObserveState observe, Consumer<DirectionType> face) {
        this.observe = observe;
        this.face = face;
    }

    void faceSource(RuntimeActor source) {
        Rectangle body = actor.getCollision().bounds;
        Rectangle origin = source.getCollision().bounds;
        face.accept(origin.x + origin.width / 2 < body.x + body.width / 2
                ? DirectionType.LEFT : DirectionType.RIGHT);
    }

    @Override public void enter(RuntimeActor actor) {
        this.actor = actor;
        actor.getIntentComponent().getIntent().horizontal = 0;
        RuntimeMotion motion = actor.getMotion();
        motion.inertia.y = 0;
        motion.velocity.y = WALKER_SCARE_JUMP_SPEED;
        motion.grounded = false;
    }

    @Override public void exit() { actor = null; }

    @Override public ActorStateSignal update(float deltaTime) {
        if (!actor.getMotion().grounded) return ActorStateSignal.NONE;
        observe.followScare();
        return ActorStateSignal.COMPLETE;
    }

    @Override public CreatureAction key() { return CreatureAction.SCARE_JUMP; }
    @Override public int movementSign() { return 0; }
}
