package com.aramirezochoa.nyamnyam.screen.game.run.ai;

import com.aramirezochoa.nyamnyam.screen.game.room.CollisionWorld;
import com.aramirezochoa.nyamnyam.screen.game.room.TerrainQueries;
import com.aramirezochoa.nyamnyam.screen.game.room.terrain.RoomPlatformMap;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.DirectionType;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.VisionField;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeActor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeExecutionContext;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimePlayerComponent;
import com.badlogic.gdx.math.Rectangle;

/** Entry point for actor-bound queries during room simulation. */
public final class AiQueries {
    private AiQueries() { }

    public static Context createContext(RuntimeActor actor) {
        return new Context(actor, RuntimeExecutionContext.currentTerrain());
    }

    /** Snapshot of the observed body, independent of subsequent target movement. */
    public record Observation(float centerX, float footY, float width, float height, boolean grounded) {
        public float distanceTo(Rectangle body) {
            float left = centerX - width / 2;
            float dx = Math.max(0, Math.max(left - (body.x + body.width), body.x - (left + width)));
            float dy = Math.max(0, Math.max(footY - (body.y + body.height), body.y - (footY + height)));
            return (float) Math.hypot(dx, dy);
        }
    }

    /** A view of the current simulation for one creature update. */
    public static final class Context {
        private final RuntimeActor actor;
        private final CollisionWorld terrain;

        private Context(RuntimeActor actor, CollisionWorld terrain) {
            this.actor = actor;
            this.terrain = terrain;
        }

        public boolean hasWallAhead(DirectionType direction, float distance) {
            return TerrainQueries.hasWallAhead(terrain, actor.getCollision().bounds, direction, distance);
        }

        public boolean hasGroundAhead(DirectionType direction, float distance) {
            return TerrainQueries.hasGroundAhead(terrain, actor.getCollision().bounds, direction, distance, 0);
        }

        public Observation observePlayer(DirectionType direction, VisionField field, float eyeHeightFraction) {
            Rectangle body = actor.getCollision().bounds;
            for (RuntimeActor target : RuntimeExecutionContext.currentWorld().getActors()) {
                if (target.getComponent(RuntimePlayerComponent.class) == null
                        || !target.getLifecycle().isActive() || !target.getCollision().active) continue;
                Rectangle bounds = target.getCollision().bounds;
                if (VisionQueries.canSee(terrain, body.x + body.width / 2, body.y + body.height * eyeHeightFraction,
                        direction, field, bounds)) {
                    return new Observation(bounds.x + bounds.width / 2, bounds.y, bounds.width, bounds.height,
                            target.getMotion().grounded);
                }
            }
            return null;
        }

        public boolean isOnSameWalkingSpan(Observation observed) {
            if (!actor.getMotion().grounded || !observed.grounded()) return false;
            Rectangle body = actor.getCollision().bounds;
            RoomPlatformMap.Profile profile = body.height <= 16 ? RoomPlatformMap.Profile.HEIGHT_16
                    : body.height <= 32 ? RoomPlatformMap.Profile.HEIGHT_32 : RoomPlatformMap.Profile.HEIGHT_48;
            RoomPlatformMap map = RuntimeExecutionContext.currentPlatforms();
            RoomPlatformMap.Span support = spanUnder(map, profile, body.x + body.width / 2, body.y, body.width);
            return support != null
                    && support == spanUnder(map, profile, observed.centerX(), observed.footY(), observed.width());
        }

        private RoomPlatformMap.Span spanUnder(RoomPlatformMap map, RoomPlatformMap.Profile profile,
                                               float centerX, float footY, float width) {
            RoomPlatformMap.Span span = map.spanAt(profile, centerX, footY);
            if (span != null) return span;
            // A grounded body can overhang the edge while one side still has support.
            span = map.spanAt(profile, centerX - width / 2 + 0.01f, footY);
            return span != null ? span : map.spanAt(profile, centerX + width / 2 - 0.01f, footY);
        }
    }
}
