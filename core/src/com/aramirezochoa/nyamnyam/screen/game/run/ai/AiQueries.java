package com.aramirezochoa.nyamnyam.screen.game.run.ai;

import com.aramirezochoa.nyamnyam.screen.game.room.CollisionWorld;
import com.aramirezochoa.nyamnyam.screen.game.room.TerrainQueries;
import com.aramirezochoa.nyamnyam.screen.game.room.TileType;
import com.aramirezochoa.nyamnyam.screen.game.room.terrain.RoomPlatformMap;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.DirectionType;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.VisionField;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeActor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeExecutionContext;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimePlayerComponent;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.Array;

import java.util.List;

import static com.aramirezochoa.nyamnyam.Constant.COLLISION_EPSILON;
import static com.aramirezochoa.nyamnyam.Constant.SUPPORT_HEIGHT_TOLERANCE;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.ROOM_RUNTIME_GRAVITY;

/** Entry point for actor-bound queries during room simulation. */
public final class AiQueries {
    private AiQueries() { }

    public static boolean hasWallAhead(RuntimeActor actor, DirectionType direction, float distance) {
        return TerrainQueries.hasWallAhead(RuntimeExecutionContext.currentTerrain(),
                actor.getCollision().bounds, direction, distance);
    }

    public static boolean hasGroundAhead(RuntimeActor actor, DirectionType direction, float distance) {
        return TerrainQueries.hasGroundAhead(RuntimeExecutionContext.currentTerrain(),
                actor.getCollision().bounds, direction, distance, 0);
    }

    public static boolean hasSupportAt(float x, float footY) {
        return TerrainQueries.hasSupportAt(RuntimeExecutionContext.currentTerrain(), x, footY);
    }

    public static boolean hasSupportAt(float leftX, float rightX, float footY) {
        return TerrainQueries.hasSupportAt(RuntimeExecutionContext.currentTerrain(), leftX, rightX, footY);
    }

    /** Estimates the landing X at takeoff height with constant horizontal speed and no collisions.
     * Positions are in tiles and speeds are in tiles per second. Horizontal speed is signed
     * and jump speed is the upward takeoff speed.
     */
    public static float projectLandingX(float startX, float horizontalSpeed, float jumpSpeed) {
        float flightTime = 2 * jumpSpeed / ROOM_RUNTIME_GRAVITY;
        return startX + horizontalSpeed * flightTime;
    }

    /** Returns the active player in the current room, or null. */
    public static RuntimeActor findPlayer() {
        Array<RuntimeActor> actors = RuntimeExecutionContext.currentWorld().getActors();
        for (int i = 0; i < actors.size; i++) {
            RuntimeActor target = actors.get(i);
            if (target.getLifecycle().isActive() && target.getCollision().active
                    && target.getComponent(RuntimePlayerComponent.class) != null) return target;
        }
        return null;
    }

    /** Tests visibility from an eye positioned at a fraction of the observer's body height. */
    public static boolean canSee(RuntimeActor observer, RuntimeActor target, DirectionType direction,
                                 VisionField field, float eyeHeightFraction) {
        CollisionWorld terrain = RuntimeExecutionContext.currentTerrain();
        Rectangle body = observer.getCollision().bounds;
        return VisionQueries.canSee(terrain, body.x + body.width / 2, body.y + body.height * eyeHeightFraction,
                direction, field, target.getCollision().bounds);
    }

    /** Horizontal gap in tiles, or -1 without shared ground on the first actor's walking profile. */
    public static float platformBodyGap(RuntimeActor first, RuntimeActor second) {
        if (!first.getMotion().grounded || !second.getMotion().grounded) return -1;
        Rectangle body = first.getCollision().bounds;
        Rectangle target = second.getCollision().bounds;
        if (body.height > RoomPlatformMap.Profile.HEIGHT_3.height) return -1;
        RoomPlatformMap.Profile profile = walkingProfile(body.height);
        RoomPlatformMap map = RuntimeExecutionContext.currentPlatforms();
        RoomPlatformMap.Span support = spanUnder(map, profile, body.x + body.width / 2, body.y, body.width);
        if (support == null || support != spanUnder(map, profile, target.x + target.width / 2, target.y, target.width))
            return -1;
        return Math.max(0, Math.max(target.x - (body.x + body.width), body.x - (target.x + target.width)));
    }

    /** Gap at the end of the current span in tiles, or -1 without a valid gap. */
    public static int gapWidthAtSpanEnd(RuntimeActor actor, DirectionType direction) {
        if (!actor.getMotion().grounded) return -1;
        Rectangle body = actor.getCollision().bounds;
        if (body.height > RoomPlatformMap.Profile.HEIGHT_3.height) return -1;
        RoomPlatformMap.Span span = spanUnder(RuntimeExecutionContext.currentPlatforms(),
                walkingProfile(body.height), body.x + body.width / 2, body.y, body.width);
        if (span == null) return -1;
        return direction == DirectionType.LEFT ? span.leftGapWidth() : span.rightGapWidth();
    }

    /** A projected rise, with horizontal intervals relative to the actor's current center. */
    public record PlatformRise(float sourceLeft, float sourceRight, float targetLeft, float targetRight, float height) { }

    /** Replaces output with rises on the actor's current support within the given horizontal offsets. */
    public static void findPlatformRises(RuntimeActor actor, float minOffsetX, float maxOffsetX,
                                         List<PlatformRise> output) {
        output.clear();
        Rectangle body = actor.getCollision().bounds;
        if (!actor.getMotion().grounded || body.height > RoomPlatformMap.Profile.HEIGHT_3.height
                || !(minOffsetX < maxOffsetX)) return;

        float center = body.x + body.width / 2;
        RoomPlatformMap map = RuntimeExecutionContext.currentPlatforms();
        RoomPlatformMap.Profile profile = walkingProfile(body.height);
        RoomPlatformMap.Span support = spanUnder(map, profile, center, body.y, body.width);
        if (support == null) return;
        for (RoomPlatformMap.PlatformRise rise : map.platformRises(profile)) {
            if (rise.from().footY() > support.footY()) break;
            if (rise.from() == support && rise.left() < center + maxOffsetX && rise.right() > center + minOffsetX) {
                output.add(new PlatformRise(rise.left() - center, rise.right() - center,
                        rise.to().left() - center, rise.to().right() - center, rise.height()));
            }
        }
    }

    /** Checks the full bounding rectangle of a jump against room bounds and solid tiles. */
    public static boolean hasJumpClearance(RuntimeActor actor, float travelX, float apexHeight) {
        CollisionWorld terrain = RuntimeExecutionContext.currentTerrain();
        Rectangle body = actor.getCollision().bounds;
        float left = body.x + Math.min(travelX, 0);
        float right = body.x + body.width + Math.max(travelX, 0);
        float top = body.y + body.height + apexHeight;
        if (!terrain.containsBounds(left, body.y, right - left, top - body.y)) return false;

        int tile = terrain.getTileSize();
        for (int row = (int) (body.y / tile); row < Math.ceil(top / tile); row++) {
            for (int col = (int) (left / tile); col < Math.ceil(right / tile); col++) {
                if (terrain.hasTile(col, row) && terrain.getTileType(col, row) == TileType.SOLID) return false;
            }
        }
        return true;
    }

    /** Checks both extremes of a landing interval against one span at takeoff height. */
    public static boolean hasLandingSupport(RuntimeActor actor, float minOffsetX, float maxOffsetX,
                                            float minBodyFraction) {
        Rectangle body = actor.getCollision().bounds;
        if (body.height > RoomPlatformMap.Profile.HEIGHT_3.height) return false;

        float firstLeft = body.x + minOffsetX;
        float lastLeft = body.x + maxOffsetX;
        float required = body.width * minBodyFraction;
        for (RoomPlatformMap.Span span : RuntimeExecutionContext.currentPlatforms().spans(walkingProfile(body.height))) {
            if (span.footY() > body.y + SUPPORT_HEIGHT_TOLERANCE) break;
            if (Math.abs(span.footY() - body.y) <= SUPPORT_HEIGHT_TOLERANCE
                    && Math.min(span.right(), firstLeft + body.width) - Math.max(span.left(), firstLeft) >= required
                    && Math.min(span.right(), lastLeft + body.width) - Math.max(span.left(), lastLeft) >= required) {
                return true;
            }
        }
        return false;
    }

    private static RoomPlatformMap.Profile walkingProfile(float height) {
        return height <= 1 ? RoomPlatformMap.Profile.HEIGHT_1
                : height <= 2 ? RoomPlatformMap.Profile.HEIGHT_2 : RoomPlatformMap.Profile.HEIGHT_3;
    }

    private static RoomPlatformMap.Span spanUnder(RoomPlatformMap map, RoomPlatformMap.Profile profile,
                                                float centerX, float footY, float width) {
        RoomPlatformMap.Span span = map.spanAt(profile, centerX, footY);
        if (span != null) return span;
        // A grounded body can overhang the edge while one side still has support.
        span = map.spanAt(profile, centerX - width / 2 + COLLISION_EPSILON, footY);
        return span != null ? span : map.spanAt(profile, centerX + width / 2 - COLLISION_EPSILON, footY);
    }
}
