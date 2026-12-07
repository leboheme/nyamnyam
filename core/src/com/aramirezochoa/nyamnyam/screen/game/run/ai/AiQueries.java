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
import com.badlogic.gdx.utils.Array;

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
     * Positions are in world pixels and speeds are in pixels per second. Horizontal speed is signed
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

    /** Horizontal gap in world pixels, or -1 without shared ground on the first actor's walking profile. */
    public static float platformBodyGap(RuntimeActor first, RuntimeActor second) {
        if (!first.getMotion().grounded || !second.getMotion().grounded) return -1;
        Rectangle body = first.getCollision().bounds;
        Rectangle target = second.getCollision().bounds;
        if (body.height > RoomPlatformMap.Profile.HEIGHT_48.height) return -1;
        RoomPlatformMap.Profile profile = walkingProfile(body.height);
        RoomPlatformMap map = RuntimeExecutionContext.currentPlatforms();
        RoomPlatformMap.Span support = spanUnder(map, profile, body.x + body.width / 2, body.y, body.width);
        if (support == null || support != spanUnder(map, profile, target.x + target.width / 2, target.y, target.width))
            return -1;
        return Math.max(0, Math.max(target.x - (body.x + body.width), body.x - (target.x + target.width)));
    }

    /** Gap at the end of the current span in world pixels, or -1 without a valid gap. */
    public static int gapWidthAtSpanEnd(RuntimeActor actor, DirectionType direction) {
        if (!actor.getMotion().grounded) return -1;
        Rectangle body = actor.getCollision().bounds;
        if (body.height > RoomPlatformMap.Profile.HEIGHT_48.height) return -1;
        RoomPlatformMap.Span span = spanUnder(RuntimeExecutionContext.currentPlatforms(),
                walkingProfile(body.height), body.x + body.width / 2, body.y, body.width);
        if (span == null) return -1;
        return direction == DirectionType.LEFT ? span.leftGapWidth() : span.rightGapWidth();
    }

    private static RoomPlatformMap.Profile walkingProfile(float height) {
        return height <= 16 ? RoomPlatformMap.Profile.HEIGHT_16
                : height <= 32 ? RoomPlatformMap.Profile.HEIGHT_32 : RoomPlatformMap.Profile.HEIGHT_48;
    }

    private static RoomPlatformMap.Span spanUnder(RoomPlatformMap map, RoomPlatformMap.Profile profile,
                                                float centerX, float footY, float width) {
        RoomPlatformMap.Span span = map.spanAt(profile, centerX, footY);
        if (span != null) return span;
        // A grounded body can overhang the edge while one side still has support.
        span = map.spanAt(profile, centerX - width / 2 + 0.01f, footY);
        return span != null ? span : map.spanAt(profile, centerX + width / 2 - 0.01f, footY);
    }
}
