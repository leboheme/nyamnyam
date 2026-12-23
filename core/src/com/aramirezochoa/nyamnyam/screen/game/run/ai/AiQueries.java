package com.aramirezochoa.nyamnyam.screen.game.run.ai;

import com.aramirezochoa.nyamnyam.screen.game.room.CollisionWorld;
import com.aramirezochoa.nyamnyam.screen.game.room.TerrainQueries;
import com.aramirezochoa.nyamnyam.screen.game.room.terrain.RoomPlatformMap;
import com.aramirezochoa.nyamnyam.screen.game.run.CharacterStats.Stat;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.DirectionType;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.VisionField;
import com.aramirezochoa.nyamnyam.screen.game.run.creatures.CreatureComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Actor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RoomSimulationContext;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.player.PlayerComponent;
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
        Actor player = activePlayer();
        if (player == null) return false;
        Rectangle body = player.getCollision().bounds;
        output.set(body.x + body.width / 2f, body.y);
        return true;
    }

    /** Writes the active player's body center, or returns false without changing output. */
    public static boolean playerCenter(Vector2 output) {
        Actor player = activePlayer();
        if (player == null) return false;
        Rectangle body = player.getCollision().bounds;
        output.set(body.x + body.width / 2, body.y + body.height / 2);
        return true;
    }

    /** Writes the next preferred air tile point toward the player, or the last reachable position. */
    public static boolean nextAirwayTileToPlayer(Actor observer, Vector2 output) {
        Actor player = activePlayer();
        return RoomSimulationContext.currentAirNavigation().nextWaypoint(observer,
                player == null ? null : player.getCollision().bounds, output);
    }

    /** Writes a terrain-safe local steering velocity, without modifying neighboring actors. */
    public static void steerAirMovement(Actor observer, Vector2 desiredVelocity, float dt,
                                        float maxSpeed, Vector2 output) {
        RoomSimulationContext.currentAirNavigation().steerMovement(observer,
                RoomSimulationContext.currentWorld().getActors(), desiredVelocity, dt, maxSpeed, output);
    }

    /** Tests player visibility from an eye positioned at a fraction of the observer's body height. */
    public static boolean canSeePlayer(Actor observer, DirectionType direction, VisionField field,
                                       float eyeHeightFraction) {
        Actor player = activePlayer();
        if (player == null) return false;
        CollisionWorld terrain = RoomSimulationContext.currentTerrain();
        Rectangle body = observer.getCollision().bounds;
        return VisionQueries.canSee(terrain, body.x + body.width / 2, body.y + body.height * eyeHeightFraction,
                direction, field, player.getCollision().bounds);
    }

    public static boolean hasWallAhead(Actor actor, DirectionType direction, float distance) {
        return TerrainQueries.hasWallAhead(RoomSimulationContext.currentTerrain(),
                actor.getCollision().bounds, direction, distance);
    }

    public static boolean hasGroundAhead(Actor actor, DirectionType direction, float distance) {
        return TerrainQueries.hasGroundAhead(RoomSimulationContext.currentTerrain(),
                actor.getCollision().bounds, direction, distance, 0);
    }

    public static boolean hasSupportAt(float leftX, float rightX, float footY) {
        return TerrainQueries.hasSupportAt(RoomSimulationContext.currentTerrain(), leftX, rightX, footY);
    }

    public static float platformBodyGapToPlayer(Actor observer) {
        Actor player = activePlayer();
        if (player == null) return -1;
        return TerrainQueries.platformBodyGap(RoomSimulationContext.currentPlatforms(),
                observer.getCollision().bounds, observer.getMotion().grounded,
                player.getCollision().bounds, player.getMotion().grounded);
    }

    public static float gapWidthAtSpanEnd(Actor actor, DirectionType direction) {
        return TerrainQueries.gapWidthAtSpanEnd(RoomSimulationContext.currentPlatforms(),
                actor.getCollision().bounds, actor.getMotion().grounded, direction);
    }

    public static RoomPlatformMap.Span findPlatformRise(Actor actor, float maxRise,
                                                        float apexMargin, float minBodyFraction) {
        return TerrainQueries.findPlatformRise(RoomSimulationContext.currentTerrain(),
                RoomSimulationContext.currentPlatforms(), actor.getCollision().bounds,
                actor.getMotion().grounded, maxRise, apexMargin, minBodyFraction);
    }

    public static RoomPlatformMap.Span findPlatformDrop(Actor actor, float minBodyFraction) {
        return TerrainQueries.findPlatformDrop(RoomSimulationContext.currentTerrain(),
                RoomSimulationContext.currentPlatforms(), actor.getCollision().bounds,
                actor.getMotion().grounded, minBodyFraction);
    }

    public static boolean hasLandingSupport(Actor actor, float minOffsetX, float maxOffsetX,
                                            float minBodyFraction) {
        return TerrainQueries.hasLandingSupport(RoomSimulationContext.currentPlatforms(),
                actor.getCollision().bounds, minOffsetX, maxOffsetX, minBodyFraction);
    }

    public static float projectLandingX(float startX, float horizontalSpeed, float jumpSpeed, float gravity) {
        return MovementProjectionQueries.projectLandingX(startX, horizontalSpeed, jumpSpeed, gravity);
    }

    public static float roomTileSize() { return RoomSimulationContext.currentTerrain().getTileSize(); }

    /**
     * Returns the probability that the observer senses the active player in the specified direction.
     * Horizontal queries compare body centers; vertical queries compare feet. No random draw is made.
     */
    public static float sense(Actor observer, SenseDirection direction, float baseChance) {
        float chance = Math.max(0f, Math.min(1f, baseChance));
        Actor player = activePlayer();
        if (player == null || !isPlayerInDirection(observer, player, direction)) return 0f;

        CreatureComponent creature = observer.getComponent(CreatureComponent.class);
        if (creature != null) {
            switch (creature.getMood()) {
                case ANGRY -> chance += CREATURE_INSTINCT_CHANCE_ADJUSTMENT;
                case SCARED -> chance -= CREATURE_INSTINCT_CHANCE_ADJUSTMENT;
                default -> { }
            }
        }
        chance += LUCK_SENSE_CHANCE_ADJUSTMENT
                * (1f - player.getComponent(PlayerComponent.class).getStat(Stat.LUCK));
        return Math.max(0f, Math.min(1f, chance));
    }

    private static Actor activePlayer() {
        Actor player = RoomSimulationContext.currentPlayer();
        return player.getLifecycle().isActive() && player.getCollision().active ? player : null;
    }

    private static boolean isPlayerInDirection(Actor observer, Actor player, SenseDirection direction) {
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
