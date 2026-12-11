package com.aramirezochoa.nyamnyam.screen.game.run.ai;

import com.aramirezochoa.nyamnyam.screen.game.room.CollisionWorld;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.DirectionType;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.VisionField;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeActor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeExecutionContext;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimePlayerComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.creatures.RuntimeCreatureComponent;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.Array;

import static com.aramirezochoa.nyamnyam.Constant.COLLISION_EPSILON;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.CREATURE_INSTINCT_CHANCE_ADJUSTMENT;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.LUCK_SENSE_CHANCE_ADJUSTMENT;

/** Actor lookup and perception queries for the active room. */
public final class AiQueries {
    private AiQueries() { }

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

    /**
     * Returns the probability that the observer senses the active player in the specified direction.
     * Horizontal queries compare body centers; vertical queries compare feet. No random draw is made.
     */
    public static float sense(RuntimeActor observer, SenseDirection direction, float baseChance) {
        float chance = Math.max(0f, Math.min(1f, baseChance));
        RuntimeActor player = findPlayer();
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
                * (1f - player.getComponent(RuntimePlayerComponent.class).getLuck());
        return Math.max(0f, Math.min(1f, chance));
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
