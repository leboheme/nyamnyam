package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.aramirezochoa.nyamnyam.screen.game.room.OpenTileGraph;
import com.aramirezochoa.nyamnyam.screen.game.run.RunSurvivalService;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.bubble.BubbleComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.player.PlayerComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.projectile.ProjectileComponent;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.Array;
import java.util.function.Consumer;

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

    /** Delivers an overlapping projectile to a receiver on a different damage layer. */
    boolean resolveProjectileImpact(Actor projectile, Actor target) {
        ProjectileComponent shot = projectile.getComponent(ProjectileComponent.class);
        if (!canDamageLayer(shot.getDamageLayer(), target)) return false;
        ProjectileReceiver receiver = target.getComponent(ProjectileReceiver.class);
        return receiver != null && receiver.onProjectileHit(target, projectile);
    }

    private boolean canDamageLayer(DamageLayer sourceLayer, Actor target) {
        DamageLayer targetLayer = target.getComponent(DamageLayer.class);
        return sourceLayer != null && targetLayer != null && sourceLayer != targetLayer;
    }

    /** Resolves a body's contact attack, with independent cooldowns for creatures. */
    public int resolveContactAttack(Actor source, AttackComponent attack, int damageHalves,
                                    float wear, float cooldownSeconds) {
        if (!source.getLifecycle().isActive() || !source.getCollision().active) return 0;
        DamageLayer layer = source.getComponent(DamageLayer.class);
        if (layer == null || !attack.isContactActive()) return 0;
        attack.placeShape(source, attackShape);
        int accepted = 0;
        for (Actor target : RoomSimulationContext.currentWorld().getActors()) {
            if (!canDamageLayer(layer, target) || !canReceiveImpact(source, target)
                    || !attack.canHitByContact(target) || !overlapsHurtbox(target, attack.minOverlap())) continue;
            if (target.getComponent(PlayerComponent.class) != null) {
                if (damageHalves > 0 && survival.hit(target, damageHalves)) accepted++;
                continue;
            }
            CombatComponent combat = target.getComponent(CombatComponent.class);
            WearReceiver receiver = target.getComponent(WearReceiver.class);
            if (combat != null && combat.isActive() && receiver != null
                    && receiver.receiveWear(target, source, wear)) {
                attack.startContactCooldown(target, cooldownSeconds);
                accepted++;
            }
        }
        return accepted;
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
        Array<Actor> actors = RoomSimulationContext.currentWorld().getActors();
        for (int index = 0; index < actors.size; index++) {
            Actor target = actors.get(index);
            Hurtboxes hurtboxes = target.getComponent(Hurtboxes.class);
            if (hurtboxes == null || !hurtboxes.isEnabled(target)) continue;
            for (int i = 0; i < hurtboxes.size(); i++) {
                hurtboxes.copyWorldBounds(target, i, burstZone);
                if (reaches(x, y, radius, burstZone)) {
                    deliverExplosion(source, target, damageHalves, -1);
                    break;
                }
            }
        }
    }

    /** Hits the origin and open cardinal neighbors, plus terrain receivers on the blast boundary. */
    public void resolveTileExplosion(Actor source, int column, int row, int damageHalves, float creatureWear) {
        OpenTileGraph graph = RoomSimulationContext.currentOpenTiles();
        graph.refresh();
        int origin = graph.nodeAt(column, row);
        if (!graph.isOpen(origin)) return;

        Array<Actor> targets = new Array<>();
        for (Actor target : RoomSimulationContext.currentWorld().getActors()) {
            if (!canReceiveImpact(source, target)) continue;
            TerrainOccupancy occupancy = target.getComponent(TerrainOccupancy.class);
            boolean adjacentReceiver = occupancy != null && target.getComponent(ExplosionReceiver.class) != null
                    && occupancy.isAdjacentTo(column, row);
            if (adjacentReceiver || overlapsBlastTiles(target, graph, origin)) targets.add(target);
        }
        // Each actor was visited once, and broken panels only affect future blasts.
        for (Actor target : targets) deliverExplosion(source, target, damageHalves, creatureWear);
    }

    private boolean overlapsBlastTiles(Actor target, OpenTileGraph graph, int origin) {
        Hurtboxes hurtboxes = target.getComponent(Hurtboxes.class);
        for (int i = 0; i < hurtboxes.size(); i++) {
            hurtboxes.copyWorldBounds(target, i, burstZone);
            if (overlapsTile(graph, origin)) return true;
            for (int j = 0; j < graph.neighborCount(origin); j++) {
                if (overlapsTile(graph, graph.neighbor(origin, j))) return true;
            }
        }
        return false;
    }

    private boolean overlapsTile(OpenTileGraph graph, int node) {
        float tile = graph.tileSize();
        float left = graph.column(node) * tile, bottom = graph.row(node) * tile;
        return burstZone.x < left + tile && burstZone.x + burstZone.width > left
                && burstZone.y < bottom + tile && burstZone.y + burstZone.height > bottom;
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
