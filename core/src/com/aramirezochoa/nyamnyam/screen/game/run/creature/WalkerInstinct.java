package com.aramirezochoa.nyamnyam.screen.game.run.creature;

import com.aramirezochoa.nyamnyam.screen.game.core.TerrainQueries;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.Entity;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.avatar.Avatar;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.avatar.GameWrapperAssistant;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.avatar.enemy.Enemy;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.avatar.enemy.EnemyType;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.avatar.main.MainAvatar;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.avatar.types.DirectionType;
import com.aramirezochoa.nyamnyam.screen.game.core.perception.VisionField;
import com.aramirezochoa.nyamnyam.screen.game.core.perception.VisionQueries;
import com.aramirezochoa.nyamnyam.screen.game.core.perception.VisionTrait;
import com.aramirezochoa.nyamnyam.screen.game.run.CreatureBurst;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.Array;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.*;

/** Timid Walker decisions; the wander rhythm is a separate composed capability. */
final class WalkerInstinct implements CreatureBehavior, VisionTrait {
    private final WanderCycle wander = new WanderCycle();
    private final Array<Entity> visible = new Array<Entity>(8);
    private Creature creature;
    private boolean wallContact;
    private float corneredTime, senseTimer, fleeDistanceRemaining;
    private VisionField vision;

    @Override public void init(Creature creature) {
        this.creature = creature;
        int tile = creature.getParent().getCollisionWorld().getTileSize();
        vision = new VisionField(WALKER_VISION_RANGE_TILES * tile,
                WALKER_VISION_HALF_ANGLE_DEGREES, WALKER_VISIBLE_SAMPLES);
        senseTimer = (creature.getId() % 10) * WALKER_SENSE_INTERVAL_SECONDS / 10;
        wander.start(WALKER_MOVE_MIN_SECONDS, WALKER_MOVE_MAX_SECONDS);
    }

    @Override public void update(float deltaTime) {
        float speed = creature.getVelocity();
        float step = speed * deltaTime;
        boolean moving = false;
        boolean fleeing = false;
        Avatar threat = null;

        if (creature.isInPortalTransit()) {
            fleeDistanceRemaining = 0;
        } else if (corneredTime > 0) {
            senseTimer -= deltaTime;
            if (senseTimer <= 0) {
                senseTimer = WALKER_SENSE_INTERVAL_SECONDS;
                threat = nearestVisibleLargerThreat();
                if (threat == null || !isWithinBurstRange(threat)) cancelCornered();
            }
        } else if (fleeDistanceRemaining <= 0) {
            senseTimer -= deltaTime;
            if (senseTimer <= 0) {
                senseTimer = WALKER_SENSE_INTERVAL_SECONDS;
                threat = nearestVisibleLargerThreat();
                if (threat != null) beginFlee(threat, step);
            }
        }

        if (corneredTime > 0) {
            corneredTime -= deltaTime;
            if (corneredTime <= 0) {
                creature.getParent().getCombatService().burst(creature, burstRadius());
                creature.getParent().getCombatService().queueFearDeath(creature);
            }
        } else if (fleeDistanceRemaining > 0 && !creature.isInPortalTransit()) {
            if (isBlockedAhead(step)) {
                finishFlee();
            } else {
                moving = true;
                fleeing = true;
            }
        } else if (!creature.isInPortalTransit()) {
            if (creature.grounded) wander.update(deltaTime, WALKER_MOVE_MIN_SECONDS, WALKER_MOVE_MAX_SECONDS,
                    WALKER_REST_MIN_SECONDS, WALKER_REST_MAX_SECONDS);
            moving = wander.isMoving();
            if (moving && creature.grounded && isBlockedAhead(step)) {
                creature.setLookingAt(creature.getLookingAt().flip());
                wander.pause(WALKER_TURN_PAUSE_SECONDS);
                moving = false;
            }
        }

        creature.setMovementX(moving ? (creature.getLookingAt() == DirectionType.RIGHT ? speed : -speed) : 0);
        float previousX = creature.box.x;
        wallContact = false;
        GameWrapperAssistant.updateEntity(creature, deltaTime, false);
        if (fleeing) {
            float direction = creature.getLookingAt() == DirectionType.RIGHT ? 1 : -1;
            fleeDistanceRemaining -= Math.max(0, (creature.box.x - previousX) * direction);
            if (wallContact || fleeDistanceRemaining <= 0) finishFlee();
        } else if (wallContact && corneredTime <= 0) {
            creature.setLookingAt(creature.getLookingAt().flip());
            wander.pause(WALKER_TURN_PAUSE_SECONDS);
        }
    }

    private void beginFlee(Avatar threat, float step) {
        Rectangle body = creature.box, other = threat.box;
        float center = body.x + body.width / 2;
        float otherCenter = other.x + other.width / 2;
        creature.setLookingAt(otherCenter >= center ? DirectionType.LEFT : DirectionType.RIGHT);
        if (isBlockedAhead(step)) {
            if (isCorneredBy(threat, step)) {
                corneredTime = WALKER_BURST_WARNING_SECONDS;
                creature.setFrightened(true);
                creature.setLookingAt(otherCenter >= center ? DirectionType.RIGHT : DirectionType.LEFT);
            }
            return;
        }
        int tile = creature.getParent().getCollisionWorld().getTileSize();
        fleeDistanceRemaining = MathUtils.random(WALKER_FLEE_MIN_TILES, WALKER_FLEE_MAX_TILES) * tile;
    }

    private void finishFlee() {
        fleeDistanceRemaining = 0;
        wander.pause(WALKER_TURN_PAUSE_SECONDS);
    }

    private void cancelCornered() {
        corneredTime = 0;
        creature.setFrightened(false);
        wander.pause(WALKER_TURN_PAUSE_SECONDS);
    }

    private Avatar nearestVisibleLargerThreat() {
        Rectangle body = creature.box;
        VisionQueries.observe(creature.getParent().getCollisionWorld(), creature.getParent().getEntityWorld(),
                creature, body.x + body.width / 2, body.y + body.height * 0.75f,
                creature.getLookingAt(), vision, visible);
        float range = WALKER_REACTION_RANGE_TILES * creature.getParent().getCollisionWorld().getTileSize();
        float nearestDistance2 = range * range;
        Avatar nearest = null;
        for (Entity candidate : visible) {
            if (!(candidate instanceof Avatar)) continue;
            Avatar avatar = (Avatar) candidate;
            if (sizeOf(avatar).ordinal() <= creature.getCreatureType().getSize().ordinal()) continue;
            float distance2 = distance2(body, avatar.box);
            if (distance2 < nearestDistance2) {
                nearest = avatar;
                nearestDistance2 = distance2;
            }
        }
        return nearest;
    }

    private CreatureSize sizeOf(Avatar avatar) {
        if (avatar instanceof Creature) return ((Creature) avatar).getCreatureType().getSize();
        if (avatar instanceof MainAvatar) return CreatureSize.MEDIUM;
        if (!(avatar instanceof Enemy)) return CreatureSize.MEDIUM;
        switch ((EnemyType) avatar.getType()) {
            case WALKER:
            case TURNER: return CreatureSize.SMALL;
            case BIG_WALKER: return CreatureSize.LARGE;
            default: return CreatureSize.MEDIUM;
        }
    }

    private float distance2(Rectangle a, Rectangle b) {
        float dx = Math.max(0, Math.max(a.x - b.x - b.width, b.x - a.x - a.width));
        float dy = Math.max(0, Math.max(a.y - b.y - b.height, b.y - a.y - a.height));
        return dx * dx + dy * dy;
    }

    private boolean isBlockedAhead(float step) {
        if (!creature.grounded) return false;
        Rectangle body = creature.box;
        return TerrainQueries.hasWallAhead(creature.getParent().getCollisionWorld(), body, creature.getLookingAt(), step)
                || !TerrainQueries.hasGroundAhead(creature.getParent().getCollisionWorld(), body,
                        creature.getLookingAt(), step, 0);
    }

    private boolean isCorneredBy(Avatar threat, float step) {
        Rectangle body = creature.box, other = threat.box;
        float center = body.x + body.width / 2;
        float otherCenter = other.x + other.width / 2;
        boolean threatBehind = creature.getLookingAt() == DirectionType.LEFT ? otherCenter >= center : otherCenter <= center;
        return CreatureBurst.reaches(center, body.y + body.height / 2, burstRadius(), other)
                && threatBehind && isBlockedAhead(step);
    }

    private boolean isWithinBurstRange(Avatar threat) {
        Rectangle body = creature.box;
        return CreatureBurst.reaches(body.x + body.width / 2, body.y + body.height / 2,
                burstRadius(), threat.box);
    }

    private float burstRadius() {
        return WALKER_BURST_RADIUS_TILES * creature.getParent().getCollisionWorld().getTileSize();
    }

    @Override public VisionField getVisionField() { return vision; }
    @Override public float getVisionEyeHeightFraction() { return 0.75f; }

    @Override public void onWallContact() { wallContact = true; }
}
