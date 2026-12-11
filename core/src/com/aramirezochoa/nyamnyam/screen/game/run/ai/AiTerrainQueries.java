package com.aramirezochoa.nyamnyam.screen.game.run.ai;

import com.aramirezochoa.nyamnyam.screen.game.room.CollisionWorld;
import com.aramirezochoa.nyamnyam.screen.game.room.TerrainQueries;
import com.aramirezochoa.nyamnyam.screen.game.room.TileType;
import com.aramirezochoa.nyamnyam.screen.game.room.terrain.RoomPlatformMap;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.DirectionType;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeActor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeExecutionContext;
import com.badlogic.gdx.math.Rectangle;

import static com.aramirezochoa.nyamnyam.Constant.COLLISION_EPSILON;
import static com.aramirezochoa.nyamnyam.Constant.SUPPORT_HEIGHT_TOLERANCE;

/** Actor-bound terrain queries for the active room. */
public final class AiTerrainQueries {
    private AiTerrainQueries() { }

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

    /** Horizontal gap to the active player in tiles, or -1 without shared ground on the observer's walking profile. */
    public static float platformBodyGapToPlayer(RuntimeActor observer) {
        RuntimeActor player = RuntimeExecutionContext.currentPlayer();
        if (!player.getLifecycle().isActive() || !player.getCollision().active
                || !observer.getMotion().grounded || !player.getMotion().grounded) return -1;
        Rectangle body = observer.getCollision().bounds;
        Rectangle target = player.getCollision().bounds;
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

    /** Returns the existing support segment for a vertical jump, or null. */
    public static RoomPlatformMap.Span findPlatformRise(RuntimeActor actor, float maxRise,
                                                       float apexMargin, float minBodyFraction) {
        Rectangle body = actor.getCollision().bounds;
        if (!actor.getMotion().grounded || body.height > RoomPlatformMap.Profile.HEIGHT_3.height) return null;

        float center = body.x + body.width / 2;
        RoomPlatformMap map = RuntimeExecutionContext.currentPlatforms();
        RoomPlatformMap.Profile profile = walkingProfile(body.height);
        RoomPlatformMap.Span support = spanUnder(map, profile, center, body.y, body.width);
        if (support == null) return null;

        var links = map.verticalLinks(profile);
        for (int i = 0; i < links.size(); i++) {
            RoomPlatformMap.VerticalLink link = links.get(i);
            if (link.lower().footY() > support.footY()) break;
            if (link.lower() != support || center < link.left() || center > link.right()) continue;
            if (link.height() <= maxRise && hasBodySupport(body, link.upper(), minBodyFraction)
                    && hasJumpClearance(actor, 0, link.height() + apexMargin)) {
                return link.upper();
            }
        }
        return null;
    }

    /** Returns the first terrain support for a vertical drop through PLATFORM, or null. */
    public static RoomPlatformMap.Span findPlatformDrop(RuntimeActor actor, float minBodyFraction) {
        Rectangle body = actor.getCollision().bounds;
        if (!actor.getMotion().grounded || body.height > RoomPlatformMap.Profile.HEIGHT_3.height) return null;

        CollisionWorld terrain = RuntimeExecutionContext.currentTerrain();
        RoomPlatformMap map = RuntimeExecutionContext.currentPlatforms();
        RoomPlatformMap.Profile profile = walkingProfile(body.height);
        int tile = terrain.getTileSize();
        int sourceRow = Math.round(body.y / tile) - 1;
        if (sourceRow < 0 || Math.abs(body.y - (sourceRow + 1) * tile) > SUPPORT_HEIGHT_TOLERANCE) return null;

        int left = (int) Math.floor((body.x + COLLISION_EPSILON) / tile);
        int right = (int) Math.floor((body.x + body.width - COLLISION_EPSILON) / tile);
        boolean platform = false;
        for (int col = left; col <= right; col++) {
            TileType type = terrain.getTileType(col, sourceRow);
            if (type == TileType.PLATFORM) platform = true;
            else if (type.supportsTop()) return null;
        }
        if (!platform) return null;

        RoomPlatformMap.Span candidate = null;
        var links = map.verticalLinks(profile);
        for (int i = 0; i < links.size(); i++) {
            RoomPlatformMap.VerticalLink link = links.get(i);
            if (Math.abs(link.upper().footY() - body.y) <= SUPPORT_HEIGHT_TOLERANCE
                    && link.left() < body.x + body.width - COLLISION_EPSILON
                    && link.right() > body.x + COLLISION_EPSILON
                    && (candidate == null || link.lower().footY() > candidate.footY())) {
                candidate = link.lower();
            }
        }

        // A surface omitted by the walking profile can still stop the falling body.
        int candidateRow = candidate == null ? 0 : Math.round(candidate.footY() / tile) - 1;
        for (int row = sourceRow - 1; row >= candidateRow; row--) {
            boolean hitsSupport = false;
            for (int col = left; col <= right; col++) {
                if (!terrain.getTileType(col, row).supportsTop()) continue;
                hitsSupport = true;
                RoomPlatformMap.Span span = map.spanAt(profile, (col + 0.5f) * tile, (row + 1) * tile);
                if (span != null && hasBodySupport(body, span, minBodyFraction)) return span;
            }
            if (hitsSupport) return null;
        }
        return null;
    }

    private static boolean hasBodySupport(Rectangle body, RoomPlatformMap.Span span, float minBodyFraction) {
        return Math.min(span.right(), body.x + body.width) - Math.max(span.left(), body.x)
                >= body.width * minBodyFraction;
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
                TileType type = terrain.getTileType(col, row);
                if (type == TileType.SOLID || (type == TileType.SLAB
                        && top > (row + 1) * tile + COLLISION_EPSILON)) return false;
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
