package com.aramirezochoa.nyamnyam.screen.game.room;

import com.aramirezochoa.nyamnyam.screen.game.room.terrain.RoomPlatformMap;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.DirectionType;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.FloatArray;

import static com.aramirezochoa.nyamnyam.Constant.COLLISION_EPSILON;
import static com.aramirezochoa.nyamnyam.Constant.SUPPORT_HEIGHT_TOLERANCE;

/**
 * Read-only terrain geometry. Bounds are tiles; directions are explicit.
 * Queries observe CollisionWorld's current collision cache.
 * They neither inspect factions/AI states nor execute or simulate movement.
 */
public final class TerrainQueries {
    private static final int NO_WALL = Integer.MIN_VALUE;

    private static final float PLACEMENT_EPSILON = 0.00003125f;

    private TerrainQueries() {
    }

    /** Nearest clear origin within a bounded local search. Candidate coordinates come from tile
     * faces and room limits, not a scan of every pixel. Does not move the body after creation.
     */
    public static boolean findFreePosition(CollisionWorld world, float x, float y, float width, float height,
                                    float maxOffsetX, float maxOffsetY, Vector2 result) {
        if (isAreaClear(world, x, y, width, height)) {
            result.set(x, y);
            return true;
        }
        FloatArray placementXs = new FloatArray(16);
        FloatArray placementYs = new FloatArray(16);
        placementXs.add(x);
        placementYs.add(y);
        float tile = world.getTileSize();
        addPlacement(placementXs, tile, x, maxOffsetX);
        addPlacement(placementXs, world.getWidth() - tile - width, x, maxOffsetX);
        addPlacement(placementYs, tile, y, maxOffsetY);
        addPlacement(placementYs, world.getHeight() - tile - height, y, maxOffsetY);
        int left = (int) Math.floor((x - maxOffsetX) / tile);
        int right = (int) Math.floor((x + width + maxOffsetX) / tile);
        int bottom = (int) Math.floor((y - maxOffsetY) / tile);
        int top = (int) Math.floor((y + height + maxOffsetY) / tile);
        for (int col = left; col <= right; col++) {
            for (int row = bottom; row <= top; row++) {
                float tx = col * tile, ty = row * tile;
                if (!world.hasTile(col, row) && world.containsBounds(tx, ty, tile, tile)) continue;
                addPlacement(placementXs, tx - width, x, maxOffsetX);
                addPlacement(placementXs, tx + tile, x, maxOffsetX);
                TileType type = world.getTileType(col, row);
                float underside = type.supportsTop() && !type.blocksFromBelow() ? ty + tile : ty;
                addPlacement(placementYs, underside - height, y, maxOffsetY);
                addPlacement(placementYs, ty + tile, y, maxOffsetY);
            }
        }
        float best = Float.POSITIVE_INFINITY;
        for (int i = 0; i < placementXs.size; i++) {
            float cx = placementXs.get(i);
            for (int j = 0; j < placementYs.size; j++) {
                float cy = placementYs.get(j);
                float dx = cx - x, dy = cy - y, distance = dx * dx + dy * dy;
                if (distance >= best || !isAreaClear(world, cx, cy, width, height)) continue;
                best = distance;
                result.set(cx, cy);
            }
        }
        return best < Float.POSITIVE_INFINITY;
    }

    private static void addPlacement(FloatArray candidates, float value, float origin, float maxOffset) {
        if (Math.abs(value - origin) > maxOffset + PLACEMENT_EPSILON) return;
        for (int i = 0; i < candidates.size; i++) {
            if (Math.abs(candidates.get(i) - value) < PLACEMENT_EPSILON) return;
        }
        candidates.add(value);
    }

    /** Checks a swept box against directional faces and the playable room. */
    public static boolean canTravel(CollisionWorld world, float x, float y, float width, float height, float dx, float dy) {
        float tile=world.getTileSize();
        int steps=Math.max(1,(int)Math.ceil(Math.max(Math.abs(dx),Math.abs(dy))/(tile/2f)));
        for (int step=0;step<=steps;step++) {
            float cx=x+dx*step/steps, cy=y+dy*step/steps;
            if (!world.containsBounds(cx,cy,width,height)) return false;
            if (world.isEnclosed() && (cx < tile-PLACEMENT_EPSILON
                    || cy < tile-PLACEMENT_EPSILON
                    || cx+width > world.getWidth()-tile+PLACEMENT_EPSILON
                    || cy+height > world.getHeight()-tile+PLACEMENT_EPSILON)) return false;
        }
        int left=(int)Math.floor(Math.min(x,x+dx)/tile)-1;
        int right=(int)Math.floor((Math.max(x,x+dx)+width)/tile)+1;
        int bottom=(int)Math.floor(Math.min(y,y+dy)/tile)-1;
        int top=(int)Math.floor((Math.max(y,y+dy)+height)/tile)+1;
        for (int row=bottom;row<=top;row++) for (int col=left;col<=right;col++) {
            if (world.getTileType(col,row).crosses(x,y,width,height,dx,dy,col*tile,row*tile,tile)) return false;
        }
        return true;
    }

    /** Checks physical obstructions in either direction, independently of visibility. */
    public static boolean isSegmentClear(CollisionWorld world, float x0, float y0, float x1, float y1) {
        float tileSize = world.getTileSize();
        int left = (int) Math.floor(Math.min(x0, x1) / tileSize);
        int right = (int) Math.floor(Math.max(x0, x1) / tileSize);
        int bottom = (int) Math.floor(Math.min(y0, y1) / tileSize);
        int top = (int) Math.floor(Math.max(y0, y1) / tileSize);
        for (int tx = left; tx <= right; tx++) {
            for (int ty = bottom; ty <= top; ty++) {
                if (!world.hasTile(tx, ty)) continue;
                TileType type = world.getTileType(tx, ty);
                float tileLeft=tx*tileSize, tileBottom=ty*tileSize;
                if (type.blocksFromBelow() && intersectsTile(x0,y0,x1-x0,y1-y0,tileLeft,tileBottom,tileSize,tileSize)) return false;
                if (type.supportsTop() && intersectsTile(x0,y0,x1-x0,y1-y0,tileLeft,tileBottom+tileSize,tileSize,0)) return false;
                if (type.blocksFromLeft() && intersectsTile(x0,y0,x1-x0,y1-y0,tileLeft,tileBottom,0,tileSize)) return false;
                if (type.blocksFromRight() && intersectsTile(x0,y0,x1-x0,y1-y0,tileLeft+tileSize,tileBottom,0,tileSize)) return false;
            }
        }
        return true;
    }

    private static boolean intersectsTile(float x, float y, float dx, float dy, float left, float bottom,
                                   float width, float height) {
        float enter = 0;
        float exit = 1;
        if (dx == 0) {
            if (width == 0) { if (x != left) return false; }
            else if (x <= left || x >= left + width) return false;
        } else {
            float t0 = (left - x) / dx;
            float t1 = (left + width - x) / dx;
            enter = Math.max(enter, Math.min(t0, t1));
            exit = Math.min(exit, Math.max(t0, t1));
        }
        if (dy == 0) {
            if (height == 0) return y == bottom && enter <= exit;
            if (y <= bottom || y >= bottom + height) return false;
        } else {
            float t0 = (bottom - y) / dy;
            float t1 = (bottom + height - y) / dy;
            enter = Math.max(enter, Math.min(t0, t1));
            exit = Math.min(exit, Math.max(t0, t1));
        }
        return enter <= exit;
    }

    /**
     * Support under the leading foot after a nonnegative horizontal distance.
     */
    public static boolean hasGroundAhead(CollisionWorld world, Rectangle body, DirectionType direction,
                                         float distance, float footInset) {
        float inset = Math.min(footInset, body.width / 2);
        float x = direction == DirectionType.RIGHT
                ? body.x + body.width - inset + distance : body.x + inset - distance;
        return hasSupportAt(world, x, body.y);
    }

    /**
     * Terrain top or enclosure surface directly below a point inside the playable area.
     */
    public static boolean hasSupportAt(CollisionWorld world, float x, float footY) {
        if (!world.containsBounds(x, footY, COLLISION_EPSILON, COLLISION_EPSILON)) return false;
        if (!world.containsBounds(x, footY - 2 * COLLISION_EPSILON, COLLISION_EPSILON, COLLISION_EPSILON)) return true;
        float tile = world.getTileSize();
        int col = (int) Math.floor(x / tile);
        int row = (int) Math.floor((footY - 2 * COLLISION_EPSILON) / tile);
        return Math.abs((row + 1) * tile - footY) <= 5 * COLLISION_EPSILON
                && world.hasTile(col, row) && world.getTileType(col, row).supportsTop();
    }

    /**
     * Support anywhere along a horizontal segment in meters. Equal ends query a point.
     */
    public static boolean hasSupportAt(CollisionWorld world, float leftX, float rightX, float footY) {
        if (leftX == rightX) return hasSupportAt(world, leftX, footY);
        if (!(leftX < rightX) || !Float.isFinite(leftX) || !Float.isFinite(rightX)) return false;
        float tile = world.getTileSize();
        int first = Math.max(0, (int) Math.floor(leftX / tile));
        int end = (int) Math.ceil(Math.min(rightX, world.getWidth()) / tile);
        for (int col = first; col < end; col++) {
            float left = Math.max(leftX, col * tile);
            float right = Math.min(rightX, (col + 1) * tile);
            if (hasSupportAt(world, left + (right - left) / 2, footY)) return true;
        }
        return false;
    }

    /**
     * Sweeps a horizontal body's full height through distinct grid columns.
     */
    public static boolean hasWallAhead(CollisionWorld world, Rectangle body, DirectionType direction,
                                       float distance) {
        boolean right = direction == DirectionType.RIGHT;
        float sweepX = right ? body.x : body.x - distance;
        if (!world.containsBounds(sweepX, body.y, body.width + distance, body.height)) return true;
        float tile = world.getTileSize();
        float front = right ? body.x + body.width : body.x;
        int first = (int) Math.floor((front + (right ? COLLISION_EPSILON : -COLLISION_EPSILON)) / tile);
        int last = (int) Math.floor((front + (right ? distance + COLLISION_EPSILON : -distance - COLLISION_EPSILON)) / tile);
        int bottom = (int) Math.floor((body.y + COLLISION_EPSILON) / tile);
        int top = (int) Math.floor((body.y + body.height - COLLISION_EPSILON) / tile);
        int step = right ? 1 : -1;
        for (int col = first; right ? col <= last : col >= last; col += step) {
            for (int row = bottom; row <= top; row++) {
                if (!world.hasTile(col, row)) continue;
                TileType type = world.getTileType(col, row);
                if (type.crosses(body.x,body.y,body.width,body.height,
                        right ? distance + COLLISION_EPSILON : -distance - COLLISION_EPSILON,0,
                        col*tile,row*tile,tile)) return true;
            }
        }
        return false;
    }

    /**
     * Conservative wall-size and clearance check, not guaranteed physical jump reach.
     * All distances are nonnegative tiles. Grounded/transit checks belong to callers.
     */
    public static boolean hasClearanceOverWall(CollisionWorld world, Rectangle body, DirectionType direction,
                                               float distance, float maxHeight, float maxWidth, float clearance) {
        float tile = world.getTileSize();
        boolean right = direction == DirectionType.RIGHT;
        int step = right ? 1 : -1;
        float front = right ? body.x + body.width : body.x;
        int first = (int) Math.floor((front + step * COLLISION_EPSILON) / tile);
        int last = (int) Math.floor((front + step * (distance + COLLISION_EPSILON)) / tile);
        int row = (int) Math.floor((body.y + COLLISION_EPSILON) / tile);
        int wallCol = NO_WALL;
        for (int col = first; right ? col <= last : col >= last; col += step) {
            if (!world.hasTile(col, row)) continue;
            TileType type = world.getTileType(col, row);
            if ((right ? type.blocksFromLeft() : type.blocksFromRight())
                    && body.y + body.height > (row + 0f) * tile
                            + COLLISION_EPSILON) {
                wallCol = col;
                break;
            }
        }
        if (wallCol == NO_WALL) return false;
        int lastCol = wallCol;
        float highestTop = body.y;
        int maxColumns = (int) Math.floor(maxWidth / tile);
        for (int count = 0; ; count++) {
            int col = wallCol + step * count;
            if (!world.hasTile(col, row)) break;
            if (count >= maxColumns) return false;
            int topRow = row;
            while (world.hasTile(col, topRow)) {
                float top = (topRow + 1) * tile;
                if (top - body.y > maxHeight + COLLISION_EPSILON) return false;
                highestTop = Math.max(highestTop, top);
                topRow++;
            }
            if (!world.getTileType(col, topRow - 1).supportsTop()) return false;
            lastCol = col;
        }
        if (!isAreaClear(world, body.x, body.y, body.width, highestTop - body.y + clearance)) return false;
        float left = Math.min(wallCol, lastCol) * tile;
        float width = (Math.abs(lastCol - wallCol) + 1) * tile;
        return isAreaClear(world, left, highestTop, width, clearance);
    }

    /**
     * No physical face intersects the rectangle; decorative terrain is ignored.
     */
    public static boolean isAreaClear(CollisionWorld world, float x, float y, float width, float height) {
        if (!world.containsBounds(x, y, width, height)) return false;
        float tile = world.getTileSize();
        int left = (int) Math.floor((x + COLLISION_EPSILON) / tile);
        int right = (int) Math.floor((x + width - COLLISION_EPSILON) / tile);
        int bottom = (int) Math.floor((y + COLLISION_EPSILON) / tile);
        int top = (int) Math.floor((y + height - COLLISION_EPSILON) / tile);
        for (int col = left; col <= right; col++) {
            for (int row = bottom; row <= top; row++) {
                if (!world.hasTile(col, row)) continue;
                TileType type = world.getTileType(col, row);
                if (type.overlaps(x,y,width,height,col*tile,row*tile,tile)) return false;
            }
        }
        return true;
    }

    /** Horizontal body gap on shared walking support, or -1 without shared ground. */
    public static float platformBodyGap(RoomPlatformMap map, Rectangle body, boolean grounded,
                                        Rectangle target, boolean targetGrounded) {
        if (!grounded || !targetGrounded || body.height > RoomPlatformMap.Profile.HEIGHT_3.height) return -1;
        RoomPlatformMap.Profile profile = walkingProfile(body.height);
        RoomPlatformMap.Span support = spanUnder(map, profile, body.x + body.width / 2, body.y, body.width);
        if (support == null || support != spanUnder(map, profile, target.x + target.width / 2, target.y, target.width))
            return -1;
        return Math.max(0, Math.max(target.x - (body.x + body.width), body.x - (target.x + target.width)));
    }

    /** Gap at the end of the current span in meters, or -1 without a valid gap. */
    public static float gapWidthAtSpanEnd(RoomPlatformMap map, Rectangle body, boolean grounded,
                                        DirectionType direction) {
        if (!grounded || body.height > RoomPlatformMap.Profile.HEIGHT_3.height) return -1;
        RoomPlatformMap.Span span = spanUnder(map, walkingProfile(body.height),
                body.x + body.width / 2, body.y, body.width);
        if (span == null) return -1;
        return direction == DirectionType.LEFT ? span.leftGapWidth() : span.rightGapWidth();
    }

    /** Existing support segment for a vertical jump, or null. */
    public static RoomPlatformMap.Span findPlatformRise(CollisionWorld world, RoomPlatformMap map,
                                                         Rectangle body, boolean grounded, float maxRise,
                                                         float apexMargin, float minBodyFraction) {
        if (!grounded || body.height > RoomPlatformMap.Profile.HEIGHT_3.height) return null;

        float center = body.x + body.width / 2;
        RoomPlatformMap.Profile profile = walkingProfile(body.height);
        RoomPlatformMap.Span support = spanUnder(map, profile, center, body.y, body.width);
        if (support == null) return null;

        var links = map.verticalLinks(profile);
        for (int i = 0; i < links.size(); i++) {
            RoomPlatformMap.VerticalLink link = links.get(i);
            if (link.lower().footY() > support.footY()) break;
            if (link.lower() != support || center < link.left() || center > link.right()) continue;
            if (link.height() <= maxRise && hasBodySupport(body, link.upper(), minBodyFraction)
                    && hasJumpClearance(world, body, 0, link.height() + apexMargin)) {
                return link.upper();
            }
        }
        return null;
    }

    /** First terrain support for a vertical drop through PLATFORM, or null. */
    public static RoomPlatformMap.Span findPlatformDrop(CollisionWorld world, RoomPlatformMap map,
                                                         Rectangle body, boolean grounded, float minBodyFraction) {
        if (!grounded || body.height > RoomPlatformMap.Profile.HEIGHT_3.height) return null;

        RoomPlatformMap.Profile profile = walkingProfile(body.height);
        float tile = world.getTileSize();
        int sourceRow = Math.round(body.y / tile) - 1;
        if (sourceRow < 0 || Math.abs(body.y - (sourceRow + 1) * tile) > SUPPORT_HEIGHT_TOLERANCE) return null;

        int left = (int) Math.floor((body.x + COLLISION_EPSILON) / tile);
        int right = (int) Math.floor((body.x + body.width - COLLISION_EPSILON) / tile);
        boolean platform = false;
        for (int col = left; col <= right; col++) {
            TileType type = world.getTileType(col, sourceRow);
            if (type.blocksFromBelow()) return null;
            if (type.supportsTop()) platform = true;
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
                if (!world.getTileType(col, row).supportsTop()) continue;
                hitsSupport = true;
                RoomPlatformMap.Span span = map.spanAt(profile, (col + 0.5f) * tile, (row + 1) * tile);
                if (span != null && hasBodySupport(body, span, minBodyFraction)) return span;
            }
            if (hitsSupport) return null;
        }
        return null;
    }

    /** Checks the full bounding rectangle of a jump against room bounds and solid tiles. */
    public static boolean hasJumpClearance(CollisionWorld world, Rectangle body, float travelX, float apexHeight) {
        float left = body.x + Math.min(travelX, 0);
        float right = body.x + body.width + Math.max(travelX, 0);
        float top = body.y + body.height + apexHeight;
        if (!world.containsBounds(left, body.y, right - left, top - body.y)) return false;

        float tile = world.getTileSize();
        for (int row = (int) (body.y / tile); row < Math.ceil(top / tile); row++) {
            for (int col = (int) (left / tile); col < Math.ceil(right / tile); col++) {
                TileType type = world.getTileType(col, row);
                TileType sides = type.blocksFromBelow() ? type : TileType.fromMask(type.getMask() & 6);
                if (sides.overlaps(left,body.y,right-left,top-body.y,col*tile,row*tile,tile)) return false;
            }
        }
        return true;
    }

    /** Checks both extremes of a landing interval against one span at takeoff height. */
    public static boolean hasLandingSupport(RoomPlatformMap map, Rectangle body, float minOffsetX,
                                            float maxOffsetX, float minBodyFraction) {
        if (body.height > RoomPlatformMap.Profile.HEIGHT_3.height) return false;

        float firstLeft = body.x + minOffsetX;
        float lastLeft = body.x + maxOffsetX;
        float required = body.width * minBodyFraction;
        for (RoomPlatformMap.Span span : map.spans(walkingProfile(body.height))) {
            if (span.footY() > body.y + SUPPORT_HEIGHT_TOLERANCE) break;
            if (Math.abs(span.footY() - body.y) <= SUPPORT_HEIGHT_TOLERANCE
                    && Math.min(span.right(), firstLeft + body.width) - Math.max(span.left(), firstLeft) >= required
                    && Math.min(span.right(), lastLeft + body.width) - Math.max(span.left(), lastLeft) >= required) {
                return true;
            }
        }
        return false;
    }

    private static boolean hasBodySupport(Rectangle body, RoomPlatformMap.Span span, float minBodyFraction) {
        return Math.min(span.right(), body.x + body.width) - Math.max(span.left(), body.x)
                >= body.width * minBodyFraction;
    }

    private static RoomPlatformMap.Profile walkingProfile(float height) {
        return height <= 0.5f ? RoomPlatformMap.Profile.HEIGHT_HALF
                : height <= 1 ? RoomPlatformMap.Profile.HEIGHT_1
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

    /**
     * Grid DDA: each crossed cell is checked once. Corner-touching opaque cells block sight.
     */
    public static boolean hasLineOfSight(CollisionWorld world, float fromX, float fromY, float toX, float toY) {
        float tile = world.getTileSize();
        int col = (int) Math.floor(fromX / tile), row = (int) Math.floor(fromY / tile);
        int endCol = (int) Math.floor(toX / tile), endRow = (int) Math.floor(toY / tile);
        float dx = toX - fromX, dy = toY - fromY;
        int sx = dx > 0 ? 1 : dx < 0 ? -1 : 0;
        int sy = dy > 0 ? 1 : dy < 0 ? -1 : 0;
        float stepX = sx == 0 ? Float.POSITIVE_INFINITY : Math.abs(tile / dx);
        float stepY = sy == 0 ? Float.POSITIVE_INFINITY : Math.abs(tile / dy);
        float nextX = sx == 0 ? Float.POSITIVE_INFINITY : ((col + (sx > 0 ? 1 : 0)) * tile - fromX) / dx;
        float nextY = sy == 0 ? Float.POSITIVE_INFINITY : ((row + (sy > 0 ? 1 : 0)) * tile - fromY) / dy;
        if (blocksSight(world, col, row, fromX, fromY, dx, dy)) return false;
        while (col != endCol || row != endRow) {
            float crossX = col == endCol ? Float.POSITIVE_INFINITY : nextX;
            float crossY = row == endRow ? Float.POSITIVE_INFINITY : nextY;
            if (crossX == crossY) {
                if (blocksSight(world, col + sx, row, fromX, fromY, dx, dy)
                        || blocksSight(world, col, row + sy, fromX, fromY, dx, dy)) return false;
                col += sx;
                row += sy;
                nextX += stepX;
                nextY += stepY;
            } else if (crossX < crossY) {
                col += sx;
                nextX += stepX;
            } else {
                row += sy;
                nextY += stepY;
            }
            if (blocksSight(world, col, row, fromX, fromY, dx, dy)) return false;
        }
        return true;
    }

    private static boolean blocksSight(CollisionWorld world, int col, int row,
                                       float x, float y, float dx, float dy) {
        if (!world.blocksSight(col, row)) return false;
        TileType type = world.getTileType(col, row);
        float tile = world.getTileSize();
        if (type == TileType.NO_BLOCK || type.blocksFromBelow()) return true; // Excluded/outside room area.
        float left=col*tile, bottom=row*tile;
        if (type.supportsTop() && intersectsFace(x,y,dx,dy,left,bottom+tile,tile,true)) return true;
        if (type.blocksFromLeft() && intersectsFace(x,y,dx,dy,left,bottom,tile,false)) return true;
        return type.blocksFromRight() && intersectsFace(x,y,dx,dy,left+tile,bottom,tile,false);
    }

    private static boolean intersectsFace(float x,float y,float dx,float dy,float fx,float fy,float length,boolean horizontal) {
        float delta=horizontal ? dy : dx, origin=horizontal ? y : x, line=horizontal ? fy : fx;
        float start=horizontal ? x : y, travel=horizontal ? dx : dy, edge=horizontal ? fx : fy;
        if (delta==0) return origin==line && Math.max(start,start+travel)>=edge && Math.min(start,start+travel)<=edge+length;
        float t=(line-origin)/delta, hit=start+t*travel;
        return t>=0 && t<=1 && hit>=edge && hit<=edge+length;
    }
}
