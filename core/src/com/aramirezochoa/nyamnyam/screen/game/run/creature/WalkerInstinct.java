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
import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorStateExitListener;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorStateMachine;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorStateSignal;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.Array;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.*;

/** Timid Walker decisions; its organic idle rhythm is a separate composed capability. */
final class WalkerInstinct implements CreatureBehavior, VisionTrait {
    private final ActorStateMachine<Creature, CreatureAction> states = new ActorStateMachine<Creature, CreatureAction>();
    private final Array<Entity> visible = new Array<Entity>(8);
    private Creature creature;
    private boolean wallContact;
    private float fatalProximityTime, burstDelay, senseTimer, fleeDistanceRemaining;
    private VisionField vision;

    @Override public void init(Creature creature) {
        this.creature = creature;
        int tile = creature.getParent().getCollisionWorld().getTileSize();
        vision = new VisionField(WALKER_VISION_RANGE_TILES * tile,
                WALKER_VISION_HALF_ANGLE_DEGREES, WALKER_VISIBLE_SAMPLES);
        senseTimer = (creature.getId() % 10) * WALKER_SENSE_INTERVAL_SECONDS / 10;
        registerStates();
        chooseInitialIdleState();
    }

    private void registerStates() {
        states.register(CreatureAction.ADVANCE, new TimedCreatureState(
                CreatureAction.ADVANCE, 1, WALKER_MOVE_MIN_SECONDS, WALKER_MOVE_MAX_SECONDS));
        states.register(CreatureAction.OBSERVE,
                new ObserveCreatureState(WALKER_OBSERVE_SIDE_SECONDS));
        states.register(CreatureAction.RETREAT, new TimedCreatureState(
                CreatureAction.RETREAT, -1, WALKER_BACK_UP_MIN_SECONDS, WALKER_BACK_UP_MAX_SECONDS, true));
        states.register(CreatureAction.REST, new TimedCreatureState(
                CreatureAction.REST, 0, WALKER_IDLE_REST_MIN_SECONDS, WALKER_IDLE_REST_MAX_SECONDS));
        states.register(CreatureAction.FLEE, new StaticCreatureState(CreatureAction.FLEE));
        states.register(CreatureAction.FATAL_PROXIMITY, new StaticCreatureState(
                CreatureAction.FATAL_PROXIMITY, 10, true));
        states.register(CreatureAction.BURST_DELAY, new StaticCreatureState(
                CreatureAction.BURST_DELAY, 100, false));
        states.onEnd(CreatureAction.ADVANCE, CreatureAction.OBSERVE);
        states.onEnd(CreatureAction.RETREAT, CreatureAction.OBSERVE);
        states.onExit(CreatureAction.FLEE, new ActorStateExitListener<Creature>() {
            @Override public void onExit(Creature creature) { fleeDistanceRemaining = 0; }
        });
        states.start(CreatureAction.OBSERVE, creature);
    }

    @Override public void update(float deltaTime) {
        float speed = creature.getVelocity();
        float step = speed * deltaTime;
        boolean moving = false;
        boolean fleeing = false;
        boolean directionChanged = false;
        int idleMovementSign = 0;
        Avatar threat = null;

        if (burstDelay > 0) {
            // Once fear has committed the death, losing sight no longer cancels the fuse.
        } else if (creature.isInPortalTransit()) {
            fleeDistanceRemaining = 0;
            if (fatalProximityTime > 0) cancelFatalProximity();
        } else if (fatalProximityTime > 0) {
            senseTimer -= deltaTime;
            if (senseTimer <= 0) {
                senseTimer = WALKER_SENSE_INTERVAL_SECONDS;
                threat = nearestVisibleLargerThreat();
                if (threat == null || !isWithinBurstRange(threat)) cancelFatalProximity();
            }
        } else if (fleeDistanceRemaining <= 0) {
            senseTimer -= deltaTime;
            if (senseTimer <= 0) {
                senseTimer = WALKER_SENSE_INTERVAL_SECONDS;
                threat = nearestVisibleLargerThreat();
                if (threat != null) beginFlee(threat, step);
            }
        }

        if (burstDelay > 0) {
            burstDelay -= deltaTime;
            if (burstDelay <= 0) {
                creature.getParent().getCombatService().burst(creature, burstRadius());
                creature.getParent().getCombatService().queueFearDeath(creature);
            }
        } else if (fatalProximityTime > 0) {
            fatalProximityTime -= deltaTime;
            if (fatalProximityTime <= 0) {
                burstDelay = MathUtils.random(WALKER_BURST_DELAY_MIN_SECONDS, WALKER_BURST_DELAY_MAX_SECONDS);
                transitionTo(CreatureAction.BURST_DELAY);
            }
        } else if (fleeDistanceRemaining > 0 && !creature.isInPortalTransit()) {
            if (isBlockedAhead(creature.getLookingAt(), step)) {
                finishFlee(true);
            } else {
                moving = true;
                fleeing = true;
            }
        } else if (!creature.isInPortalTransit()) {
            if (creature.grounded) {
                ActorStateSignal signal = states.update(creature, deltaTime);
                if (signal != ActorStateSignal.COMPLETE
                        && states.is(CreatureAction.OBSERVE)
                        && states.consumeTurnRequest()) {
                    lookAt(creature.getLookingAt().flip(), "OBSERVE_TURN");
                    directionChanged = true;
                }
                if (signal == ActorStateSignal.COMPLETE) chooseNextIdleState();
            }
            idleMovementSign = states.movementSign();
            if (idleMovementSign != 0) {
                DirectionType movementDirection = idleMovementSign > 0
                        ? creature.getLookingAt() : creature.getLookingAt().flip();
                if (creature.grounded && isBlockedAhead(movementDirection, step)) {
                    // The random phase may request a direction with no room. Use the
                    // available side immediately; only observe when both sides are blocked.
                    lookAt(movementDirection.flip(), "BLOCKED_MOVEMENT");
                    directionChanged = true;
                    if (!isBlockedAhead(creature.getLookingAt(), step)) {
                        transitionTo(CreatureAction.ADVANCE);
                        idleMovementSign = 1;
                        moving = true;
                    } else {
                        transitionTo(CreatureAction.OBSERVE);
                        idleMovementSign = 0;
                    }
                } else moving = true;
            }
        }

        float facing = creature.getLookingAt() == DirectionType.RIGHT ? 1 : -1;
        creature.setMovementX(moving ? facing * (fleeing ? 1 : idleMovementSign) * speed : 0);
        float previousX = creature.box.x;
        wallContact = false;
        GameWrapperAssistant.updateEntity(creature, deltaTime, false);
        if (fleeing) {
            float direction = creature.getLookingAt() == DirectionType.RIGHT ? 1 : -1;
            fleeDistanceRemaining -= Math.max(0, (creature.box.x - previousX) * direction);
            if (wallContact) finishFlee(true);
            else if (fleeDistanceRemaining <= 0) finishFlee(false);
        } else if (wallContact && !directionChanged && idleMovementSign != 0
                && fatalProximityTime <= 0 && burstDelay <= 0) {
            lookAt(creature.getLookingAt().flip(), "WALL_CONTACT");
            transitionTo(CreatureAction.OBSERVE);
        }
    }

    @Override public CreatureAction getAction() {
        CreatureAction action = states.currentKey();
        return action == null ? CreatureAction.REST : action;
    }

    @Override public DirectionType getFacingOverride(Creature creature) {
        return states.facingOverride(creature);
    }

    private void beginFlee(Avatar threat, float step) {
        Rectangle body = creature.box, other = threat.box;
        float center = body.x + body.width / 2;
        float otherCenter = other.x + other.width / 2;
        lookAt(otherCenter >= center ? DirectionType.LEFT : DirectionType.RIGHT, "FLEE_AWAY");
        if (isBlockedAhead(creature.getLookingAt(), step)) {
            boolean cornered = isCorneredBy(threat, step);
            lookAt(otherCenter >= center ? DirectionType.RIGHT : DirectionType.LEFT, "FLEE_BLOCKED_LOOK_BACK");
            senseTimer = 0;
            transitionTo(CreatureAction.OBSERVE);
            if (cornered) {
                fatalProximityTime = WALKER_FATAL_PROXIMITY_SECONDS;
                creature.setFrightened(true);
                transitionTo(CreatureAction.FATAL_PROXIMITY);
            }
            return;
        }
        int tile = creature.getParent().getCollisionWorld().getTileSize();
        fleeDistanceRemaining = MathUtils.random(WALKER_FLEE_MIN_TILES, WALKER_FLEE_MAX_TILES) * tile;
        transitionTo(CreatureAction.FLEE);
    }

    private void finishFlee(boolean blocked) {
        fleeDistanceRemaining = 0;
        // After creating distance, look back toward the threat before resuming idle.
        lookAt(creature.getLookingAt().flip(), "FLEE_FINISHED_LOOK_BACK");
        if (blocked) {
            senseTimer = 0;
        }
        transitionTo(CreatureAction.OBSERVE);
    }

    private void cancelFatalProximity() {
        fatalProximityTime = 0;
        creature.setFrightened(false);
        transitionTo(CreatureAction.OBSERVE);
    }

    private void chooseInitialIdleState() {
        if (MathUtils.randomBoolean()) transitionTo(CreatureAction.OBSERVE);
        else transitionTo(CreatureAction.ADVANCE);
    }

    private void chooseNextIdleState() {
        if (states.is(CreatureAction.ADVANCE) || states.is(CreatureAction.RETREAT)) {
            transitionTo(CreatureAction.OBSERVE);
            return;
        }
        if (states.is(CreatureAction.REST)) {
            if (MathUtils.randomBoolean(0.65f)) transitionTo(CreatureAction.ADVANCE);
            else restartState(CreatureAction.OBSERVE);
            return;
        }
        float choice = MathUtils.random();
        if (choice < 0.35f) transitionTo(CreatureAction.RETREAT);
        else if (choice < 0.7f) transitionTo(CreatureAction.ADVANCE);
        else transitionTo(CreatureAction.REST);
    }

    private void transitionTo(CreatureAction action) {
        states.transitionTo(action, creature);
    }

    private void restartState(CreatureAction action) {
        states.restart(action, creature);
    }

    private void lookAt(DirectionType direction, String reason) {
        creature.setLookingAt(direction);
    }

    private Avatar nearestVisibleLargerThreat() {
        Rectangle body = creature.box;
        VisionQueries.observe(creature.getParent().getCollisionWorld(), creature.getParent().getEntityWorld(),
                creature, body.x + body.width / 2, body.y + body.height * 0.75f,
                getVisionDirection(creature), vision, visible);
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

    private boolean isBlockedAhead(DirectionType direction, float step) {
        if (!creature.grounded) return false;
        Rectangle body = creature.box;
        return TerrainQueries.hasWallAhead(creature.getParent().getCollisionWorld(), body, direction, step)
                || !TerrainQueries.hasGroundAhead(creature.getParent().getCollisionWorld(), body,
                        direction, step, 0);
    }

    private boolean isCorneredBy(Avatar threat, float step) {
        Rectangle body = creature.box, other = threat.box;
        float center = body.x + body.width / 2;
        float otherCenter = other.x + other.width / 2;
        boolean threatBehind = creature.getLookingAt() == DirectionType.LEFT ? otherCenter >= center : otherCenter <= center;
        return CreatureBurst.reaches(center, body.y + body.height / 2, burstRadius(), other)
                && threatBehind && isBlockedAhead(creature.getLookingAt(), step);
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
    @Override public DirectionType getVisionDirection(Avatar observer) {
        return states.is(CreatureAction.RETREAT)
                ? observer.getLookingAt().flip()
                : observer.getLookingAt();
    }

    @Override public void onWallContact() { wallContact = true; }
}
