package com.aramirezochoa.nyamnyam.screen.game.run.creatures;

import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Actor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.ActorComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.AirRecoveryComponent;

/** Applies swarm membership and restores free terrain only when this fly becomes the leader. */
final class RedFlySwarmMember implements ActorComponent {
    private final RedFlySwarm swarm;
    private final Actor member;
    private final AirRecoveryComponent recovery = new AirRecoveryComponent(false);

    RedFlySwarmMember(RedFlySwarm swarm, Actor member) {
        this.swarm = swarm;
        this.member = member;
        swarm.join(member);
    }

    RedFlySwarm getSwarm() { return swarm; }

    @Override public void update(float dt, Actor actor) {
        swarm.refreshLeader();
        if (swarm.isLeader(actor)) {
            recovery.update(dt, actor);
            swarm.advance(dt);
        }
    }

    @Override public void dispose() {
        swarm.leave(member);
    }
}
