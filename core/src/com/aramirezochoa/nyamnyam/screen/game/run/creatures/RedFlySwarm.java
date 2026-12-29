package com.aramirezochoa.nyamnyam.screen.game.run.creatures;

import com.aramirezochoa.nyamnyam.screen.game.room.TerrainCollisionProfile;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Actor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.CombatComponent;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Array;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.*;

/** Keeps one room's red flies together around the oldest available leader. */
final class RedFlySwarm {
    private final Array<Actor> members = new Array<>();
    private Actor leader;
    private float angle;

    void join(Actor member) {
        members.add(member);
        refreshLeader();
    }

    void leave(Actor member) {
        members.removeValue(member, true);
        refreshLeader();
    }

    boolean isLeader(Actor member) {
        return leader == member;
    }

    void refreshLeader() {
        if (!available(leader)) {
            leader = null;
            for (Actor member : members) {
                if (available(member)) {
                    leader = member;
                    break;
                }
            }
        }
        for (Actor member : members) {
            member.getCollision().terrainProfile = member == leader
                    ? TerrainCollisionProfile.SOLID_ONLY : TerrainCollisionProfile.ROOM_BOUNDS;
        }
    }

    private boolean available(Actor member) {
        if (member == null || !member.getLifecycle().isActive() || !member.getCollision().active) return false;
        CombatComponent combat = member.getComponent(CombatComponent.class);
        return combat != null && combat.isActive();
    }

    void advance(float dt) {
        angle = (angle + MOSQUITO_ORBIT_RADIANS_PER_SECOND * dt) % MathUtils.PI2;
    }

    boolean orbitPoint(Actor member, Vector2 output) {
        if (leader == null || members.size < 2) return false;
        int slot = 0;
        for (Actor other : members) {
            if (other == member) break;
            if (other != leader) slot++;
        }
        float phase = angle + MathUtils.PI2 * slot / (members.size - 1);
        Rectangle body = leader.getCollision().bounds;
        output.set(body.x + body.width / 2 + MathUtils.cos(phase) * MOSQUITO_ORBIT_RADIUS,
                body.y + body.height / 2 + MathUtils.sin(phase) * MOSQUITO_ORBIT_RADIUS);
        return true;
    }
}
