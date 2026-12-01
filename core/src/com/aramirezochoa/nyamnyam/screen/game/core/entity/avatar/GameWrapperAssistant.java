package com.aramirezochoa.nyamnyam.screen.game.core.entity.avatar;

import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.Pool;
import com.aramirezochoa.nyamnyam.Constant;
import com.aramirezochoa.nyamnyam.screen.game.core.TileType;
import com.aramirezochoa.nyamnyam.screen.game.core.CollisionWorld;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.Entity;
import com.aramirezochoa.nyamnyam.screen.game.core.BodyMotion;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.avatar.enemy.Enemy;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.projectile.Projectile;

/**
 * Created by boheme on 13/01/15.
 */
public class GameWrapperAssistant {

    public static final float FLOOR_SUPPORT_INSET = 5f;

    private static Pool<Rectangle> rectPool = new Pool<Rectangle>() {
        @Override
        protected Rectangle newObject() {
            return new Rectangle();
        }
    };
    private static Pool<Vector2> pointPool = new Pool<Vector2>() {
        @Override
        protected Vector2 newObject() {
            return new Vector2();
        }
    };
    private static Array<Rectangle> tiles = new Array<Rectangle>();

    public static void updateEntity(Entity entity, float deltaTime, boolean collideAllTiles) {
        updateEntity(entity, deltaTime, collideAllTiles, 0);
    }

    /** Updates an entity and keeps the requested speed when a collision blocks one movement axis. */
    public static void updateEntity(Entity entity, float deltaTime, boolean collideAllTiles, float collisionSpeed) {
        BodyMotion motion = entity.getMotion();
        if (motion != null) motion.beginStep(deltaTime);

        if (motion == null) entity.velocity.add(Constant.GRAVITY).add(entity.acceleration);
        else {
            entity.velocity.x += Constant.GRAVITY.x + entity.acceleration.x;
            motion.accelerateVertical(entity.velocity, Constant.GRAVITY.y + entity.acceleration.y);
        }

        float ownX = entity.velocity.x - (motion == null ? 0 : motion.getInertiaX());
        if (Math.abs(ownX) < 1) entity.setMovementX(0);

        if (motion == null) {
            entity.velocity.y = Math.max(entity.getMaxNegativeVelocity(),
                    Math.min(entity.getMaxPositiveVelocity(), entity.velocity.y));
        } else {
            motion.limitVertical(entity.velocity, entity.getMaxNegativeVelocity(), entity.getMaxPositiveVelocity());
        }

        if (entity.getParent().getPortalService() != null
                && entity.getParent().getPortalService().tryMove(entity,
                        entity.velocity.x * deltaTime, entity.velocity.y * deltaTime)) {
            entity.dampOwnVelocity();
            return;
        }
        entity.velocity.scl(deltaTime);
        float requestedX = entity.velocity.x;
        float requestedY = entity.velocity.y;

        // Check collisions
        checkSides(entity);
        checkBottom(entity);
        CollisionWorld collisionWorld = entity.getParent().getCollisionWorld();
        if (collideAllTiles || collisionWorld.isEnclosed()) {
            checkTop(entity);
        }
        checkCollisionX(entity, collisionWorld, collideAllTiles);
        checkCollisionY(entity, collisionWorld, collideAllTiles);

        boolean blockedX = requestedX != 0 && entity.velocity.x == 0;
        boolean blockedY = requestedY != 0 && entity.velocity.y == 0;
        if (motion != null) motion.contactTiles(blockedX, blockedY);
        if (collisionSpeed > 0 && (blockedX || blockedY) && entity.velocity.len2() > 0) {
            float ix = motion == null ? 0 : motion.getInertiaX() * deltaTime;
            float iy = motion == null ? 0 : motion.getInertiaY() * deltaTime;
            entity.velocity.sub(ix, iy);
            if (!entity.velocity.isZero()) entity.velocity.nor().scl(collisionSpeed * deltaTime);
            entity.velocity.add(ix, iy);
        }

        checkContainment(entity, collisionWorld);
        if (motion != null) motion.contactTiles(requestedX != 0 && entity.velocity.x == 0,
                requestedY != 0 && entity.velocity.y == 0);
        entity.position.add(entity.velocity);
        entity.velocity.scl(1 / deltaTime);
        entity.dampOwnVelocity();
    }

    public static void updateBoss(Entity entity, float deltaTime) {

        if (Math.abs(entity.velocity.x) < 1) {
            entity.velocity.x = 0;
        }

        entity.velocity.scl(deltaTime);

        // Check collisions
        checkSides(entity);
        CollisionWorld collisionWorld = entity.getParent().getCollisionWorld();
        int tileSize = collisionWorld.getTileSize();
        if (entity.position.y < tileSize) {
            entity.position.y = tileSize;
            entity.velocity.y = 0;
        }
        if (entity.position.y + entity.dimension.y > collisionWorld.getHeight() - tileSize) {
            entity.position.y = collisionWorld.getHeight() - tileSize - entity.dimension.y;
            entity.velocity.y = 0;
        }

        entity.position.add(entity.velocity);
        entity.velocity.scl(1 / deltaTime);
        entity.dampOwnVelocity();
    }

    public static void updateProjectile(Projectile projectile, float deltaTime, boolean tileCollision) {
        // Enclosed JSON rooms also have implicit walls and excluded areas, not just tiles.
        if (tileCollision && projectile.getParent().getCollisionWorld().isEnclosed()) {
            updateEntity(projectile, deltaTime, true);
            return;
        }
        BodyMotion motion = projectile.getMotion();
        if (motion != null) motion.beginStep(deltaTime);
        if (motion == null) projectile.velocity.add(Constant.GRAVITY).add(projectile.acceleration);
        else {
            projectile.velocity.x += Constant.GRAVITY.x + projectile.acceleration.x;
            motion.accelerateVertical(projectile.velocity, Constant.GRAVITY.y + projectile.acceleration.y);
        }

        float ownX = projectile.velocity.x - (motion == null ? 0 : motion.getInertiaX());
        if (Math.abs(ownX) < 1) projectile.setMovementX(0);
        if (motion == null) projectile.velocity.y = Math.max(projectile.getMaxNegativeVelocity(), projectile.velocity.y);
        else motion.limitVertical(projectile.velocity, projectile.getMaxNegativeVelocity(), Float.MAX_VALUE);

        projectile.velocity.scl(deltaTime);

        float requestedX = projectile.velocity.x, requestedY = projectile.velocity.y;
        if (tileCollision) {
            checkCollisionX(projectile, projectile.getParent().getCollisionWorld(), true);
            checkCollisionY(projectile, projectile.getParent().getCollisionWorld(), true);
        }

        if (tileCollision && motion != null) motion.contactTiles(requestedX != 0 && projectile.velocity.x == 0,
                requestedY != 0 && projectile.velocity.y == 0);
        projectile.position.add(projectile.velocity);
        projectile.velocity.scl(1 / deltaTime);
        projectile.dampOwnVelocity();
    }

    public static void updateEntityNoCollisions(Entity entity, float deltaTime) {

        BodyMotion motion = entity.getMotion();
        if (motion != null) motion.beginStep(deltaTime);
        if (motion == null) entity.velocity.add(Constant.GRAVITY).add(entity.acceleration);
        else {
            entity.velocity.x += Constant.GRAVITY.x + entity.acceleration.x;
            motion.accelerateVertical(entity.velocity, Constant.GRAVITY.y + entity.acceleration.y);
        }

        float ownX = entity.velocity.x - (motion == null ? 0 : motion.getInertiaX());
        if (Math.abs(ownX) < 1) entity.setMovementX(0);
        if (motion == null) {
            entity.velocity.y = Math.max(entity.getMaxNegativeVelocity(),
                    Math.min(entity.getMaxPositiveVelocity(), entity.velocity.y));
        } else motion.limitVertical(entity.velocity, entity.getMaxNegativeVelocity(), entity.getMaxPositiveVelocity());

        entity.velocity.scl(deltaTime);

        entity.position.add(entity.velocity);
        entity.velocity.scl(1 / deltaTime);
        entity.dampOwnVelocity();
    }

    private static void checkContainment(Entity entity, CollisionWorld world) {
        if (!world.isEnclosed()) return;
        float dx = entity.velocity.x;
        float allowedX = containedMove(world, entity, entity.position.x, entity.position.y,
                entity.dimension.x, entity.dimension.y, dx, true);
        if (allowedX != dx) {
            entity.position.x += allowedX;
            entity.velocity.x = 0;
            entity.notifyWall();
        }
        float dy = entity.velocity.y;
        float allowedY = containedMove(world, entity, entity.position.x, entity.position.y,
                entity.dimension.x, entity.dimension.y, dy, false);
        if (allowedY != dy) {
            entity.position.y += allowedY;
            entity.velocity.y = 0;
            if (dy < 0) entity.grounded = true;
        }
    }

    private static float containedMove(CollisionWorld world, Entity entity, float x, float y, float width, float height,
                                       float distance, boolean horizontal) {
        if (distance == 0) return 0;
        int steps = Math.max(1, (int) Math.ceil(Math.abs(distance) / (world.getTileSize() / 2f)));
        float lastValid = 0;
        for (int step = 1; step <= steps; step++) {
            float fraction = step / (float) steps;
            if (world.containsBounds(entity, x + (horizontal ? distance * fraction : 0),
                    y + (horizontal ? 0 : distance * fraction), width, height)) {
                lastValid = fraction;
                continue;
            }
            float firstInvalid = fraction;
            for (int refinement = 0; refinement < 10; refinement++) {
                float middle = (lastValid + firstInvalid) / 2f;
                if (world.containsBounds(entity, x + (horizontal ? distance * middle : 0),
                        y + (horizontal ? 0 : distance * middle), width, height)) {
                    lastValid = middle;
                } else {
                    firstInvalid = middle;
                }
            }
            return distance * lastValid;
        }
        return distance;
    }

    private static void checkCollisionX(Entity entity, CollisionWorld collisionWorld, boolean collideAllTiles) {

        Rectangle avatarRect = createRectangleFromEntity(entity);
        avatarRect.x += entity.velocity.x;

        // Points of interest
        Vector2 sidePosition = pointPool.obtain();
        sidePosition.x = entity.velocity.x > 0 ? avatarRect.x + avatarRect.width : avatarRect.x;
        sidePosition.y = avatarRect.y + 5;

        int startX, startY, endX, endY;
        if (entity.velocity.x > 0) {
            startX = endX = (int) (avatarRect.x + avatarRect.width);
        } else {
            startX = endX = (int) (avatarRect.x);
        }
        startY = (int) (entity.position.y);
        endY = (int) (entity.position.y + entity.dimension.y);
        getTiles(startX, startY, endX, endY, tiles, collisionWorld, entity.velocity.x > 0);

        boolean walled = false;
        for (Rectangle tile : tiles) {
            if (avatarRect.overlaps(tile)) {
                int tileSize = collisionWorld.getTileSize();
                TileType tileType = collisionWorld.getTileType((int) tile.x / tileSize, (int) tile.y / tileSize);
                if (collideAllTiles && tileType != TileType.PLATFORM) {
                    if (entity.velocity.x > 0) {
                        entity.position.x = tile.x - entity.dimension.x;
                    } else if (entity.velocity.x < 0) {
                        entity.position.x = tile.x + tile.width;
                    }
                    entity.velocity.x = 0;
                    walled = true;
                } else {
                    if (!TileType.NO_BLOCK.equals(tileType)) {
                        if (tileType == TileType.SOLID || tileType.checkCollisionX(entity.position.x + entity.dimension.x / 2, entity.position.y, sidePosition.x, sidePosition.y, tile)) {
                            if (entity.velocity.x > 0) {
                                entity.position.x = tile.x - entity.dimension.x;
                            } else if (entity.velocity.x < 0) {
                                entity.position.x = tile.x + tile.width;
                            }
                            entity.velocity.x = 0;
                            walled = true;
                        }
                    }
                }
            }
        }
        if (walled) entity.notifyWall();

        pointPool.free(sidePosition);
        rectPool.free(avatarRect);
    }

    private static void checkCollisionY(Entity entity, CollisionWorld collisionWorld, boolean collideAllTiles) {

        Rectangle avatarRect = rectPool.obtain();
        avatarRect.set(entity.position.x, entity.position.y, entity.dimension.x, entity.dimension.y);
        avatarRect.x += entity.velocity.x;
        avatarRect.y += entity.velocity.y;
        if (avatarRect.y < 0) avatarRect.y = 0;

        // Points of interest
        Rectangle collisionPoint = rectPool.obtain();
        collisionPoint.set(avatarRect.x, entity.velocity.y > 0 ? avatarRect.y + avatarRect.height : avatarRect.y, entity.dimension.x, 1);

        int startX, startY, endX, endY;
        if (entity.velocity.y <= 0) {
            startY = (int) (avatarRect.y);
            endY = (int) (avatarRect.y) + collisionWorld.getTileSize();
        } else {
            startY = endY = (int) (avatarRect.y + avatarRect.height);
        }
        // Solid ceilings/support must cover the full body, including a corner overlap.
        float inset = collisionWorld.isEnclosed() ? 0 : FLOOR_SUPPORT_INSET;
        startX = (int) (avatarRect.x + inset);
        endX = (int) (avatarRect.x + avatarRect.getWidth() - inset);
        getTiles(startX, startY, endX, endY, tiles, collisionWorld, entity.velocity.x >= 0);

        entity.grounded = collisionWorld.isEnclosed()
                && entity.position.y <= collisionWorld.getTileSize()
                && entity.velocity.y <= 0;
        // It gets the tiles ordered depending on the direction side (left/right)
        for (Rectangle tile : tiles) {
            if (avatarRect.overlaps(tile)) {
                int tileSize = collisionWorld.getTileSize();
                TileType tileType = collisionWorld.getTileType((int) tile.x / tileSize, (int) tile.y / tileSize);
                if (!collideAllTiles && tileType != TileType.SOLID
                        && (tile.x + tile.width <= avatarRect.x + FLOOR_SUPPORT_INSET
                        || tile.x >= avatarRect.x + avatarRect.width - FLOOR_SUPPORT_INSET)) continue;
                if (collideAllTiles && tileType != TileType.PLATFORM) {
                    if (entity.velocity.y > 0) {
                        entity.position.y = tile.y - entity.dimension.y;
                    } else if (entity.velocity.y < 0) {
                        entity.position.y = tile.y + tile.height;
                        entity.grounded = true;
                    }
                    entity.velocity.y = 0;
                } else {
                    if (!TileType.NO_BLOCK.equals(tileType)) {
                        if (entity.velocity.y > 0 && tileType.blocksFromBelow()
                                && entity.position.y + entity.dimension.y <= tile.y + 0.01f) {
                            entity.position.y = tile.y - entity.dimension.y;
                            entity.velocity.y = 0;
                        } else if (entity.velocity.y <= 0) {
                            Vector2 intersection = tileType.checkCollisionY(entity.position.x + entity.dimension.x / 2, entity.position.y, collisionPoint.x, collisionPoint.y, tile);
                            if (intersection != null) {
                                entity.position.y = intersection.y;
                                entity.velocity.y = 0;
                                entity.grounded = true;
                            }
                        }
                    }
                }
            }
        }

        rectPool.free(collisionPoint);
        rectPool.free(avatarRect);
    }

    private static void checkTop(Entity entity) {
        CollisionWorld collisionWorld = entity.getParent().getCollisionWorld();
        float top = collisionWorld.getHeight() - collisionWorld.getTileSize();
        if (collisionWorld.isEnclosed()) {
            float nextTop = entity.position.y + entity.velocity.y + entity.dimension.y;
            if (nextTop > top) {
                entity.position.y = top - entity.dimension.y;
                entity.velocity.y = 0;
            }
        } else if (entity.position.y > collisionWorld.getHeight() + entity.dimension.y) {
            entity.position.y = -entity.dimension.y;
        }
    }

    private static void checkBottom(Entity entity) {
        CollisionWorld collisionWorld = entity.getParent().getCollisionWorld();
        float bottom = collisionWorld.getTileSize();
        if (collisionWorld.isEnclosed()) {
            float nextBottom = entity.position.y + entity.velocity.y;
            if (nextBottom < bottom) {
                entity.position.y = bottom;
                entity.velocity.y = 0;
                entity.grounded = true;
            }
        } else if (entity.position.y < -entity.dimension.y) {
            entity.position.y = collisionWorld.getHeight();
        }
    }

    private static void checkSides(Entity entity) {
        CollisionWorld collisionWorld = entity.getParent().getCollisionWorld();
        float tileSize = collisionWorld.getTileSize();
        if (collisionWorld.isEnclosed() && collisionWorld.containsBounds(entity,
                entity.position.x, entity.position.y, entity.dimension.x, entity.dimension.y)) return;
        if (entity.position.x < tileSize) {
            entity.position.x = tileSize;
            entity.velocity.x = 0;
            entity.notifyWall();
        }
        if (entity.position.x + entity.dimension.x > collisionWorld.getWidth() - tileSize) {
            entity.position.x = collisionWorld.getWidth() - entity.dimension.x - tileSize;
            entity.velocity.x = 0;
            entity.notifyWall();
        }

        /*if (entity.position.y < 0) {
            if (entity.position.x < Constant.SCREEN_HOLE_LIMIT_0) {
                entity.position.x = Constant.SCREEN_HOLE_LIMIT_0;
                entity.velocity.x = 0;
            } else if (entity.position.x > Constant.SCREEN_HOLE_LIMIT_3) {
                entity.position.x = Constant.SCREEN_HOLE_LIMIT_3 - entity.dimension.x;
                entity.velocity.x = 0;
            } else if (entity.position.x > Constant.SCREEN_HOLE_LIMIT_1 && entity.position.x < (Constant.SCREEN_WIDTH / 2)) {
                entity.position.x = Constant.SCREEN_HOLE_LIMIT_1 - entity.dimension.x;
                entity.velocity.x = 0;
            } else if (entity.position.x > Constant.SCREEN_HOLE_LIMIT_1 && entity.position.x < Constant.SCREEN_HOLE_LIMIT_2) {
                entity.position.x = Constant.SCREEN_HOLE_LIMIT_2;
                entity.velocity.x = 0;
            }
        }*/
    }

    private static void getTiles(int startX, int startY, int endX, int endY, Array<Rectangle> tiles, CollisionWorld collisionWorld, boolean right) {
        int tileSize = collisionWorld.getTileSize();
        rectPool.freeAll(tiles);
        tiles.clear();

        if (right) {
            for (int y = startY / tileSize; y <= endY / tileSize; y++) {
                for (int x = startX / tileSize; x <= endX / tileSize; x++) {
                    if (collisionWorld.hasTile(x, y)) {
                        Rectangle rect = rectPool.obtain();
                        rect.set(x * tileSize, y * tileSize, tileSize, tileSize);
                        tiles.add(rect);
                    }
                }
            }
        } else {
            for (int y = startY / tileSize; y <= endY / tileSize; y++) {
                for (int x = endX / tileSize; x >= startX / tileSize; x--) {
                    if (collisionWorld.hasTile(x, y)) {
                        Rectangle rect = rectPool.obtain();
                        rect.set(x * tileSize, y * tileSize, tileSize, tileSize);
                        tiles.add(rect);
                    }
                }
            }
        }
    }

    private static Rectangle createRectangleFromEntity(Entity entity) {
        Rectangle rect = rectPool.obtain();
        rect.set(entity.position.x, entity.position.y, entity.dimension.x, entity.dimension.y);
        return rect;
    }

    public static boolean isNextStepGrounded(Enemy enemy, CollisionWorld collisionWorld) {
        boolean isGrounded = false;
        Rectangle avatarRect = rectPool.obtain();
        avatarRect.set(enemy.position.x, enemy.position.y, enemy.dimension.x, enemy.dimension.y);
        avatarRect.x += Math.signum(enemy.velocity.x) * (enemy.dimension.x / 2);
        float mapWidth = collisionWorld.getWidth();
        if (avatarRect.x < collisionWorld.getTileSize() || avatarRect.x > mapWidth - collisionWorld.getTileSize()) {
            avatarRect.x = enemy.position.x;
        }
        avatarRect.y -= 5f;

        // Points of interest
        Rectangle collisionPoint = rectPool.obtain();
        collisionPoint.set(avatarRect.x, avatarRect.y, enemy.dimension.x, 1);

        int startX, startY, endX, endY;
        startY = (int) (avatarRect.y);
        endY = (int) (avatarRect.y) + collisionWorld.getTileSize();
        startX = (int) avatarRect.x;
        endX = (int) (avatarRect.x + avatarRect.getWidth() - 1);

        getTiles(startX, startY, endX, endY, tiles, collisionWorld, enemy.velocity.x >= 0);

        for (Rectangle tile : tiles) {
            if (avatarRect.overlaps(tile)) {
                int tileSize = collisionWorld.getTileSize();
                TileType tileType = collisionWorld.getTileType((int) tile.x / tileSize, (int) tile.y / tileSize);
                if (!TileType.NO_BLOCK.equals(tileType)) {
                    Vector2 intersection = tileType.checkCollisionY(enemy.position.x + enemy.dimension.x / 2, enemy.position.y, collisionPoint.x, collisionPoint.y, tile);
                    if (intersection != null) {
                        isGrounded = true;
                    }
                }
            }
        }

        rectPool.free(collisionPoint);
        rectPool.free(avatarRect);
        return isGrounded;
    }
}
