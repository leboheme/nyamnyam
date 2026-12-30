package com.aramirezochoa.nyamnyam.screen.game.run.ai;

import com.aramirezochoa.nyamnyam.screen.game.room.TerrainQueries;
import com.aramirezochoa.nyamnyam.screen.game.room.terrain.RoomPlatformMap;
import com.aramirezochoa.nyamnyam.screen.game.run.CharacterStats.Stat;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.DirectionType;
import com.aramirezochoa.nyamnyam.screen.game.run.creatures.CreatureComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Actor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RoomSimulationContext;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.player.PlayerComponent;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;

import static com.aramirezochoa.nyamnyam.Constant.COLLISION_EPSILON;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.ANGRY_ROLL_CHANCE_ADJUSTMENT;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.LUCK_ROLL_CHANCE_ADJUSTMENT;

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

    /** Writes the direction and horizontal body gap on the current span. Failure leaves output unchanged. */
    public static boolean nextPlatformStepToPlayer(Actor observer, NavigationStep output) {
        Actor player = activePlayer();
        if (player == null) return false;
        Rectangle body = observer.getCollision().bounds;
        Rectangle target = player.getCollision().bounds;
        float gap = TerrainQueries.platformBodyGap(RoomSimulationContext.currentPlatforms(),
                body, observer.getMotion().grounded, target);
        if (gap < 0) return false;
        float dx = target.x + target.width / 2 - (body.x + body.width / 2);
        output.direction = Math.abs(dx) <= COLLISION_EPSILON ? observer.getIntentComponent().getIntent().facing
                : dx < 0 ? DirectionType.LEFT : DirectionType.RIGHT;
        output.distance = gap;
        return true;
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

    /** Rolls once for an outcome adverse to the active player. */
    public static boolean rollAgainstPlayer(Actor observer, float baseChance) {
        Actor player = activePlayer();
        if (player == null) return false;

        float chance = baseChance;
        CreatureComponent creature = observer.getComponent(CreatureComponent.class);
        if (creature != null && creature.isAngry()) chance += ANGRY_ROLL_CHANCE_ADJUSTMENT;
        chance += LUCK_ROLL_CHANCE_ADJUSTMENT
                * (1f - player.getComponent(PlayerComponent.class).getStat(Stat.LUCK));
        return MathUtils.random() < MathUtils.clamp(chance, 0f, 1f);
    }

    private static Actor activePlayer() {
        Actor player = RoomSimulationContext.currentPlayer();
        return player.getLifecycle().isActive() && player.getCollision().active ? player : null;
    }
}
