package com.aramirezochoa.nyamnyam.screen.game.run.runtime.prop;

import com.aramirezochoa.nyamnyam.screen.game.room.FireSpawn.State;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Actor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.AttackComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.ExplosionReceiver;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.ProjectileReceiver;

import java.util.function.Consumer;

/** Owns the flame's state and its response to projectile and explosion impacts. */
final class FireComponent implements ProjectileReceiver, ExplosionReceiver {
    private static final int HITS_TO_EXTINGUISH = 3;
    private final Consumer<State> onStateChanged;
    private State state;
    private int hits;

    FireComponent(State state, Consumer<State> onStateChanged) {
        this.state = state;
        this.onStateChanged = onStateChanged;
    }

    boolean isLit() { return state == State.LIT; }

    @Override public boolean onProjectileHit(Actor owner, Actor projectile) {
        if (!isLit()) return false;
        if (++hits == HITS_TO_EXTINGUISH) setState(owner, State.EXTINGUISHED);
        return true;
    }

    @Override public boolean onExplosionHit(Actor owner, Actor source, int damageHalves) {
        if (!isLit()) return false;
        setState(owner, State.EXTINGUISHED);
        return true;
    }

    void setState(Actor owner, State next) {
        if (state == next) return;
        state = next;
        hits = 0;
        owner.getComponent(AttackComponent.class).close();
        onStateChanged.accept(state);
    }
}
