package com.aramirezochoa.nyamnyam.screen.game.run.creatures;

import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorBehaviorState;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorStateSignal;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.DirectionType;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Actor;
import com.badlogic.gdx.math.Rectangle;

final class WaitState implements ActorBehaviorState<Actor, CreatureAction> {
    private final CreatureAction key;
    private final float duration;
    private float remaining;

    WaitState(CreatureAction key, float duration) {
        this.key = key;
        this.duration = duration;
    }

    @Override public CreatureAction key() { return key; }
    @Override public void enter(Actor actor) {
        remaining = duration;
        actor.getIntentComponent().getIntent().horizontal = 0;
    }

    void faceSource(Actor actor, Actor source) {
        Rectangle body = actor.getCollision().bounds;
        Rectangle other = source.getCollision().bounds;
        float offset = (other.x + other.width / 2) - (body.x + body.width / 2);
        if (offset != 0) {
            actor.getIntentComponent().getIntent().facing = offset < 0 ? DirectionType.LEFT : DirectionType.RIGHT;
        }
    }
    @Override public int movementSign() { return 0; }

    @Override
    public ActorStateSignal update(float dt) {
        remaining -= dt;
        return remaining <= 0 ? ActorStateSignal.COMPLETE : ActorStateSignal.NONE;
    }
}
