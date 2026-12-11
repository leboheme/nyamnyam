package com.aramirezochoa.nyamnyam.screen.game.run.ai;

import com.aramirezochoa.nyamnyam.screen.game.room.CollisionWorld;
import com.aramirezochoa.nyamnyam.screen.game.room.TerrainQueries;
import com.aramirezochoa.nyamnyam.screen.game.room.terrain.RoomPlatformMap;
import com.aramirezochoa.nyamnyam.screen.game.run.CharacterStats.Stat;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.DirectionType;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.VisionField;
import com.aramirezochoa.nyamnyam.screen.game.run.creatures.RuntimeCreatureComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeActor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeExecutionContext;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimePlayerComponent;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;

import static com.aramirezochoa.nyamnyam.Constant.COLLISION_EPSILON;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.CREATURE_INSTINCT_CHANCE_ADJUSTMENT;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.LUCK_SENSE_CHANCE_ADJUSTMENT;

/** Single query entry point for creature brains and states in the active room. */
public final class AiQueries {
    private AiQueries() { }

    /** Writes the active player's center X and foot Y, or returns false without changing output. */
    public static boolean playerPosition(Vector2 output) {
        RuntimeActor player = activePlayer();
        if (player == null) return false;
        Rectangle body = player.getCollision().bounds;
        output.set(body.x + body.width / 2f, body.y);
        return true;
    }

    /** Tests player visibility from an eye positioned at a fraction of the observer's body height. */
    public static boolean canSeePlayer(RuntimeActor observer, DirectionType direction, VisionField field,
                                       float eyeHeightFraction) {
        RuntimeActor player = activePlayer();
        if (player == null) return false;
        CollisionWorld terrain = RuntimeExecutionContext.currentTerrain();
        Rectangle body = observer.getCollision().bounds;
        return VisionQueries.canSee(terrain, body.x + body.width / 2, body.y + body.height * eyeHeightFraction,
                direction, field, player.getCollision().bounds);
    }

    public static boolean hasWallAhead(RuntimeActor actor, DirectionType direction, float distance) {
        return TerrainQueries.hasWallAhead(RuntimeExecutionContext.currentTerrain(),
                actor.getCollision().bounds, direction, distance);
    }

    public static boolean hasGroundAhead(RuntimeActor actor, DirectionType direction, float distance) {
        return TerrainQueries.hasGroundAhead(RuntimeExecutionContext.currentTerrain(),
                actor.getCollision().bounds, direction, distance, 0);
    }

    public static boolean hasSupportAt(float leftX, float rightX, float footY) {
        return TerrainQueries.hasSupportAt(RuntimeExecutionContext.currentTerrain(), leftX, rightX, footY);
    }

    public static float platformBodyGapToPlayer(RuntimeActor observer) {
        RuntimeActor player = activePlayer();
        if (player == null) return -1;
        return TerrainQueries.platformBodyGap(RuntimeExecutionContext.currentPlatforms(),
                observer.getCollision().bounds, observer.getMotion().grounded,
                player.getCollision().bounds, player.getMotion().grounded);
    }

    public static int gapWidthAtSpanEnd(RuntimeActor actor, DirectionType direction) {
        return TerrainQueries.gapWidthAtSpanEnd(RuntimeExecutionContext.currentPlatforms(),
                actor.getCollision().bounds, actor.getMotion().grounded, direction);
    }

    public static RoomPlatformMap.Span findPlatformRise(RuntimeActor actor, float maxRise,
                                                        float apexMargin, float minBodyFraction) {
        return TerrainQueries.findPlatformRise(RuntimeExecutionContext.currentTerrain(),
                RuntimeExecutionContext.currentPlatforms(), actor.getCollision().bounds,
                actor.getMotion().grounded, maxRise, apexMargin, minBodyFraction);
    }

    public static RoomPlatformMap.Span findPlatformDrop(RuntimeActor actor, float minBodyFraction) {
        return TerrainQueries.findPlatformDrop(RuntimeExecutionContext.currentTerrain(),
                RuntimeExecutionContext.currentPlatforms(), actor.getCollision().bounds,
                actor.getMotion().grounded, minBodyFraction);
    }

    public static boolean hasLandingSupport(RuntimeActor actor, float minOffsetX, float maxOffsetX,
                                            float minBodyFraction) {
        return TerrainQueries.hasLandingSupport(RuntimeExecutionContext.currentPlatforms(),
                actor.getCollision().bounds, minOffsetX, maxOffsetX, minBodyFraction);
    }

    public static float projectLandingX(float startX, float horizontalSpeed, float jumpSpeed, float gravity) {
        return MovementProjectionQueries.projectLandingX(startX, horizontalSpeed, jumpSpeed, gravity);
    }

    public static int roomTileSize() { return RuntimeExecutionContext.currentTerrain().getTileSize(); }

    /**
     * Returns the probability that the observer senses the active player in the specified direction.
     * Horizontal queries compare body centers; vertical queries compare feet. No random draw is made.
     */
    public static float sense(RuntimeActor observer, SenseDirection direction, float baseChance) {
        float chance = Math.max(0f, Math.min(1f, baseChance));
        RuntimeActor player = activePlayer();
        if (player == null || !isPlayerInDirection(observer, player, direction)) return 0f;

        RuntimeCreatureComponent creature = observer.getComponent(RuntimeCreatureComponent.class);
        if (creature != null) {
            switch (creature.getMood()) {
                case ANGRY -> chance += CREATURE_INSTINCT_CHANCE_ADJUSTMENT;
                case SCARED -> chance -= CREATURE_INSTINCT_CHANCE_ADJUSTMENT;
                default -> { }
            }
        }
        chance += LUCK_SENSE_CHANCE_ADJUSTMENT
                * (1f - player.getComponent(RuntimePlayerComponent.class).getStat(Stat.LUCK));
        return Math.max(0f, Math.min(1f, chance));
    }

    private static RuntimeActor activePlayer() {
        RuntimeActor player = RuntimeExecutionContext.currentPlayer();
        return player.getLifecycle().isActive() && player.getCollision().active ? player : null;
    }

    private static boolean isPlayerInDirection(RuntimeActor observer, RuntimeActor player, SenseDirection direction) {
        Rectangle observerBody = observer.getCollision().bounds;
        Rectangle playerBody = player.getCollision().bounds;
        float horizontal = playerBody.x + playerBody.width / 2f - (observerBody.x + observerBody.width / 2f);
        float vertical = playerBody.y - observerBody.y;
        return switch (direction) {
            case RIGHT -> horizontal > COLLISION_EPSILON;
            case LEFT -> horizontal < -COLLISION_EPSILON;
            case UP -> vertical > COLLISION_EPSILON;
            case DOWN -> vertical < -COLLISION_EPSILON;
        };
    }
}
