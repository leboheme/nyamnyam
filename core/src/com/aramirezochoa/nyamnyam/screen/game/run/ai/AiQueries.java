package com.aramirezochoa.nyamnyam.screen.game.run.ai;

import com.aramirezochoa.nyamnyam.screen.game.room.CollisionWorld;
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

/** Player perception queries for the active room. */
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
