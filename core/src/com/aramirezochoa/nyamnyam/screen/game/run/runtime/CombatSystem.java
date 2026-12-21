package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.aramirezochoa.nyamnyam.screen.game.room.CollisionWorld;
import com.aramirezochoa.nyamnyam.screen.game.room.TerrainQueries;
import com.aramirezochoa.nyamnyam.screen.game.run.RunSurvivalService;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.DirectionType;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.bubble.BubbleComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.player.PlayerComponent;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.Array;
import java.util.function.Consumer;

import static com.aramirezochoa.nyamnyam.Constant.COLLISION_EPSILON;

/** Resolves attacks between actors belonging to one area. */
public final class CombatSystem {
    private final RunSurvivalService survival;
    private final Consumer<Actor> rewardDefeat;
    private final CombatShape.Placed attackShape = new CombatShape.Placed();
    private final CombatShape.Placed hurtShape = new CombatShape.Placed();
    private final Rectangle burstZone = new Rectangle();

    public CombatSystem(RunSurvivalService survival, Consumer<Actor> rewardDefeat) {
        this.survival = survival;
        this.rewardDefeat = rewardDefeat;
    }

    public static boolean reaches(float x, float y, float radius, Rectangle body) {
        float nearestX = MathUtils.clamp(x, body.x, body.x + body.width);
        float nearestY = MathUtils.clamp(y, body.y, body.y + body.height);
        float dx = x - nearestX, dy = y - nearestY;
        return dx * dx + dy * dy <= radius * radius;
    }

    /** Resolves this activation at the source's current position and returns effects accepted. */
    public int resolveAttack(Actor source, AttackComponent attack) {
        if (!attack.hasContactsRemaining() || !source.getLifecycle().isActive() || !source.getCollision().active) return 0;
        attack.placeShape(source, attackShape);

        Array<Actor> actors = RoomSimulationContext.currentWorld().getActors();
        int accepted = 0;
        for (int i = 0; i < actors.size && attack.hasContactsRemaining(); i++) {
            Actor target = actors.get(i);
            if (canReceiveImpact(source, target) && attack.canContact(target)
                    && overlapsHurtbox(target, attack.minOverlap())
                    && attack.deliverContact(source, target)) {
                accepted++;
            }
        }
        return accepted;
    }

    /** Resolves body contact at the current position using the target's active hurtboxes. */
    public void resolveBodyContact(Actor source, Actor target, int damageHalves) {
        if (!source.getCollision().active || !canReceiveImpact(source, target)) return;
        CombatShape.body().place(source, DirectionType.RIGHT, attackShape);
        if (overlapsHurtbox(target, 0)) hit(source, target, damageHalves);
    }

    private boolean overlapsHurtbox(Actor target, float minOverlap) {
        Hurtboxes hurtboxes = target.getComponent(Hurtboxes.class);
        for (int i = 0; i < hurtboxes.size(); i++) {
            hurtboxes.placeShape(target, i, hurtShape);
            if (CombatOverlap.overlaps(attackShape, hurtShape, minOverlap)) return true;
        }
        return false;
    }

    /** Delivers an impact to an actor with active vulnerable zones. */
    public boolean hit(Actor attacker, Actor target, int damageHalves) {
        return hit(attacker, target, damageHalves, false);
    }

    private boolean hit(Actor attacker, Actor target, int damageHalves, boolean lethalToCreatures) {
        if (damageHalves < 0 || !canReceiveImpact(attacker, target)) return false;
        if (target.getComponent(PlayerComponent.class) != null) {
            if (damageHalves == 0) return false;
            return survival.hit(target, damageHalves);
        }
        CombatComponent combat = target.getComponent(CombatComponent.class);
        if (combat == null) return false;
        if (lethalToCreatures && combat.requestDefeat(attacker)) return true;
        return combat.receiveHit(attacker);
    }

    private boolean canReceiveImpact(Actor source, Actor target) {
        if (source == target || !source.getLifecycle().isActive() || !target.getLifecycle().isActive()
                || !target.getCollision().active) return false;
        Hurtboxes hurtboxes = target.getComponent(Hurtboxes.class);
        return hurtboxes != null && hurtboxes.isEnabled(target);
    }

    /** Applies a radial impact once per vulnerable actor, preserving the source's attribution. */
    public void resolveExplosion(Actor source, float x, float y, float radius, int damageHalves) {
        resolveExplosion(source, x, y, radius, damageHalves, -1, false);
    }

    /** Nonnegative creature wear replaces the legacy lethal impact; terrain can shield targets. */
    public void resolveExplosion(Actor source, float x, float y, float radius, int damageHalves,
                                 float creatureWear, boolean blockedByTerrain) {
        Array<Actor> actors = RoomSimulationContext.currentWorld().getActors();
        CollisionWorld terrain = blockedByTerrain ? RoomSimulationContext.currentTerrain() : null;
        Array<Actor> reachedTargets = blockedByTerrain ? new Array<>() : null;
        for (int index = 0; index < actors.size; index++) {
            Actor target = actors.get(index);
            Hurtboxes hurtboxes = target.getComponent(Hurtboxes.class);
            if (hurtboxes == null || !hurtboxes.isEnabled(target)) continue;
            for (int i = 0; i < hurtboxes.size(); i++) {
                hurtboxes.copyWorldBounds(target, i, burstZone);
                if (reaches(x, y, radius, burstZone)
                        && (!blockedByTerrain || exposed(terrain, x, y, radius, burstZone,
                                target.getComponent(TerrainOccupancy.class) != null))) {
                    if (blockedByTerrain) reachedTargets.add(target);
                    else deliverExplosion(source, target, damageHalves, creatureWear);
                    break;
                }
            }
        }
        // Keep terrain and targets fixed until the entire blast has been evaluated.
        if (reachedTargets != null) {
            for (Actor target : reachedTargets) deliverExplosion(source, target, damageHalves, creatureWear);
        }
    }

    private boolean exposed(CollisionWorld terrain, float x, float y, float radius, Rectangle zone,
                            boolean terrainTarget) {
        float nearestX = MathUtils.clamp(x, zone.x, zone.x + zone.width);
        float nearestY = MathUtils.clamp(y, zone.y, zone.y + zone.height);
        if (visibleImpactPoint(terrain, x, y, nearestX, nearestY, radius, terrainTarget)) return true;
        if (visibleImpactPoint(terrain, x, y, zone.x + zone.width / 2, zone.y + zone.height / 2, radius, terrainTarget)) return true;
        return visibleImpactPoint(terrain, x, y, zone.x, zone.y, radius, terrainTarget)
                || visibleImpactPoint(terrain, x, y, zone.x + zone.width, zone.y, radius, terrainTarget)
                || visibleImpactPoint(terrain, x, y, zone.x, zone.y + zone.height, radius, terrainTarget)
                || visibleImpactPoint(terrain, x, y, zone.x + zone.width, zone.y + zone.height, radius, terrainTarget);
    }

    private boolean visibleImpactPoint(CollisionWorld terrain, float x, float y, float tx, float ty, float radius,
                                       boolean terrainTarget) {
        float dx = tx - x, dy = ty - y;
        float distanceSquared = dx * dx + dy * dy;
        if (distanceSquared > radius * radius) return false;
        if (terrainTarget) {
            // Stop just before a destructible's own occupied cell, keeping other terrain opaque.
            if (distanceSquared <= COLLISION_EPSILON * COLLISION_EPSILON) return true;
            float fraction = 1 - COLLISION_EPSILON / (float) Math.sqrt(distanceSquared);
            tx = x + dx * fraction;
            ty = y + dy * fraction;
        }
        return TerrainQueries.hasLineOfSight(terrain, x, y, tx, ty);
    }

    private void deliverExplosion(Actor source, Actor target, int damageHalves, float creatureWear) {
        BubbleComponent bubble = target.getComponent(BubbleComponent.class);
        ExplosionReceiver receiver = target.getComponent(ExplosionReceiver.class);
        if (receiver != null) {
            if (canReceiveImpact(source, target)) receiver.onExplosionHit(target, source, damageHalves);
        } else if (bubble != null && target.getCollision().active) {
            bubble.requestBurst(target, source, creatureWear >= 0 ? creatureWear : damageHalves);
        } else if (creatureWear >= 0 && target.getComponent(PlayerComponent.class) == null) {
            WearReceiver wear = target.getComponent(WearReceiver.class);
            CombatComponent combat = target.getComponent(CombatComponent.class);
            if (wear != null && combat != null && combat.isActive() && canReceiveImpact(source, target)) {
                wear.receiveWear(target, source, creatureWear);
            }
        } else {
            hit(source, target, damageHalves, true);
        }
    }

    public void update(ActorWorld world) {
        for (int i = world.getActors().size - 1; i >= 0; i--) {
            Actor actor = world.getActors().get(i);
            CombatComponent combat = actor.getComponent(CombatComponent.class);
            if (combat == null || !combat.consumeDefeatRequest()) continue;
            rewardDefeat.accept(actor);
            actor.getLifecycle().requestRemoval();
        }
    }
}
