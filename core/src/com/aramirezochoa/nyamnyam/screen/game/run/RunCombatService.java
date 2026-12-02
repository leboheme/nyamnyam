package com.aramirezochoa.nyamnyam.screen.game.run;

import com.aramirezochoa.nyamnyam.media.MediaManager;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.avatar.enemy.Enemy;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.avatar.Avatar;
import com.aramirezochoa.nyamnyam.screen.game.run.creature.Creature;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.avatar.types.DirectionType;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.bubble.Bubble;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.projectile.Projectile;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.projectile.ProjectileType;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.state.projectile.ProjectileStateFactory;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.avatar.main.MainAvatar;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.*;

/** Prototype JSON combat rules. Locomotion and bubble contact physics remain independent. */
public class RunCombatService {
    private final AreaRuntime context;
    private final Array<DefeatedBodyFlight> defeatedFlights = new Array<DefeatedBodyFlight>();

    private final Array<SeparatedSoul> souls = new Array<SeparatedSoul>();
    private final Array<CombatResident> fearDeaths = new Array<CombatResident>();
    private final Array<CreatureBurst> bursts = new Array<CreatureBurst>();
    private final ShapeRenderer soulRenderer = new ShapeRenderer();

    public RunCombatService(AreaRuntime context) {
        this.context = context;
    }

    /** A valid body impact extracts its soul, or restores an already separated soul. */
    public boolean hit(Projectile attack, Enemy enemy) {
        return hit(attack, (CombatResident) enemy);
    }

    public boolean hit(Projectile attack, Creature creature) {
        return hit(attack, (CombatResident) creature);
    }

    private boolean hit(Projectile attack, CombatResident resident) {
        Avatar enemy = resident.getBody();
        if (!enemy.isCollisionActive() || attack.isInPortalTransit()
                || enemy instanceof Enemy && ((Enemy) enemy).isBoss() || !attack.registerImpact(enemy.getId())) return false;
        context.getMediaManager().playSound(MediaManager.SOUND_HIT_PROJECTILE);
        SeparatedSoul existing = findSoul(resident);
        if (existing != null) {
            souls.removeValue(existing, true);
            resident.restoreSoul();
        } else {
            float direction = attack.getLookingAt() == DirectionType.LEFT ? -1 : 1;
            resident.separateSoul();
            // A small recoil uses the same terrain clearance as the soul, without teleporting through tiles.
            float distance = direction * context.getCollisionWorld().getTileSize() * SOUL_BODY_PUSH_TILES;
            int steps = Math.max(1, (int) Math.ceil(Math.abs(distance)));
            for (int i = 0; i < steps; i++) {
                if (!context.getBubbleTerrain().canOccupy(enemy.position.x + distance / steps,
                        enemy.position.y, enemy.dimension.x, enemy.dimension.y)) break;
                enemy.setPosition(enemy.position.x + distance / steps, enemy.position.y);
            }
            souls.add(new SeparatedSoul(resident, direction, context.getCollisionWorld().getTileSize(),
                    context.getBubbleTerrain()));
        }
        if (attack.getType() != ProjectileType.SPIKE && attack.getType() != ProjectileType.BOMB) {
            attack.setEnabled(false);
            attack.setCurrentState(ProjectileStateFactory.explode(attack, false));
        }
        return true;
    }

    public void release(Enemy enemy, float x, float y, DirectionType facing) {
        enemy.anger(true);
        enemy.escapeBubble(x, y, facing);
    }

    /** Debug action: same resolution and rewards as a remate, without changing run state. */
    public int defeatAllEnemies() {
        int defeated = 0;
        // Defeat transfers bodies out of the live collection; iterate backwards.
        for (int i = context.getEntityWorld().getEnemies().size - 1; i >= 0; i--) {
            defeat(context.getEntityWorld().getEnemies().get(i));
            defeated++;
        }
        for (int i = context.getEntityWorld().getCreatures().size - 1; i >= 0; i--) {
            defeat(context.getEntityWorld().getCreatures().get(i), true);
            defeated++;
        }
        for (int i = souls.size - 1; i >= 0; i--) {
            SeparatedSoul soul = souls.get(i);
            if (soul.isDevoured()) {
                defeat(soul.host, true);
                defeated++;
            }
        }
        for (int i = context.getEntityWorld().getBubbles().size - 1; i >= 0; i--) {
            Bubble bubble = context.getEntityWorld().getBubbles().get(i);
            if (bubble.hasCapturedEnemy() && bubble.isEnabled()) {
                // The owning bubble clears its reference before resolving/freeing the captive.
                bubble.resolveBurst();
                defeated++;
            }
        }
        return defeated;
    }

    private SeparatedSoul findSoul(CombatResident resident) {
        for (SeparatedSoul soul : souls) if (soul.host == resident) return soul;
        return null;
    }

    public void defeat(Enemy enemy) {
        defeat(enemy, true);
    }

    /** Resolve a creature's fear death after entity iteration, without deciding a reward. */
    public void queueFearDeath(Creature creature) {
        if (creature.isEnabled() && !fearDeaths.contains(creature, true)) {
            creature.setEnabled(false);
            fearDeaths.add(creature);
        }
    }

    /** One instantaneous hit per nearby body; the retained burst is visual only. */
    public void burst(Creature source, float radius) {
        float x = source.box.x + source.box.width / 2;
        float y = source.box.y + source.box.height / 2;
        bursts.add(new CreatureBurst(x, y, radius));
        MainAvatar player = context.getMainAvatar();
        if (player != null && player.isCollisionActive() && CreatureBurst.reaches(x, y, radius, player.box)) {
            context.getSurvivalService().hit(player);
        }
        for (Creature creature : context.getEntityWorld().getCreatures()) {
            if (creature != source && creature.isCollisionActive()
                    && CreatureBurst.reaches(x, y, radius, creature.box)) {
                creature.receiveCreatureAttack(source);
            }
        }
        for (Enemy enemy : context.getEntityWorld().getEnemies()) {
            if (enemy.isCollisionActive() && CreatureBurst.reaches(x, y, radius, enemy.box)) {
                enemy.receiveCreatureAttack(source);
            }
        }
    }

    private void defeat(CombatResident resident, boolean reward) {
        for (DefeatedBodyFlight flight : defeatedFlights) if (flight.enemy == resident.getBody()) return;
        SeparatedSoul soul = findSoul(resident);
        if (reward && (soul == null || !soul.isDevoured())) rewardDefeat(resident);
        if (soul != null) souls.removeValue(soul, true);
        launchDefeatedEnemy(resident);
    }

    private void rewardDefeat(CombatResident resident) {
        context.getMediaManager().playSound(MediaManager.SOUND_HIT_PROJECTILE);
        context.getDropService().onDefeat(resident);
    }

    private void launchDefeatedEnemy(CombatResident resident) {
        resident.restoreSoul();
        Avatar enemy = resident.getBody();
        float direction = context.getMainAvatar() == null || enemy.position.x >= context.getMainAvatar().position.x
                ? 1 : -1;
        defeatedFlights.add(new DefeatedBodyFlight(resident, direction, context.getCollisionWorld()));
    }

    public void update(float deltaTime) {
        for (int i = fearDeaths.size - 1; i >= 0; i--) defeat(fearDeaths.get(i), false);
        fearDeaths.clear();
        for (int i = bursts.size - 1; i >= 0; i--) if (bursts.get(i).update(deltaTime)) bursts.removeIndex(i);
        // Projectile impacts have already resolved. Contact wins over timeout in this phase.
        MainAvatar player = context.getMainAvatar();
        for (int i = souls.size - 1; i >= 0; i--) {
            SeparatedSoul soul = souls.get(i);
            if (soul.isDevoured()) {
                if (soul.updateWhip(deltaTime)) {
                    souls.removeIndex(i);
                    launchDefeatedEnemy(soul.host);
                }
                continue;
            }
            soul.update(deltaTime);
            if (!context.getToothHealth().isDefeated() && player != null
                    && player.isCollisionActive() && player.box.overlaps(soul.bounds)) {
                soul.devour();
                rewardDefeat(soul.host);
                // Remove the defeated body immediately; the visual tether owns the short delay.
                soul.host.beginDefeatedFlight();
            } else if (soul.isExpired()) {
                soul.host.restoreSoul();
                souls.removeIndex(i);
            }
        }
        for (int i = defeatedFlights.size - 1; i >= 0; i--) {
            DefeatedBodyFlight flight = defeatedFlights.get(i);
            if (flight.isFading()) {
                if (!flight.updateDeathFade(deltaTime)) continue;
                flight.enemy.free();
                defeatedFlights.removeIndex(i);
            } else if (flight.update(deltaTime)) {
                onDefeatedEnemyLanded(flight);
            }
        }
    }

    /** Future durable enemies can resolve this landing into another combat cycle. */
    private void onDefeatedEnemyLanded(DefeatedBodyFlight flight) {
        flight.startDeathFade();
    }

    public boolean hasUnresolvedDefeatedEnemies() {
        for (SeparatedSoul soul : souls) if (soul.host.getRoomRole() == RoomRole.ENEMY) return true;
        for (DefeatedBodyFlight flight : defeatedFlights) if (flight.host.getRoomRole() == RoomRole.ENEMY) return true;
        return false;
    }

    public void render(Batch batch) {
        for (SeparatedSoul soul : souls) if (soul.isDevoured()) soul.enemy.render(batch);
        if (souls.size > 0) {
            soulRenderer.setProjectionMatrix(batch.getProjectionMatrix());
            soulRenderer.begin(ShapeRenderer.ShapeType.Filled);
            for (SeparatedSoul soul : souls) soul.render(soulRenderer);
            soulRenderer.end();
        }
        if (bursts.size > 0) {
            soulRenderer.setProjectionMatrix(batch.getProjectionMatrix());
            soulRenderer.begin(ShapeRenderer.ShapeType.Line);
            for (CreatureBurst burst : bursts) burst.render(soulRenderer);
            soulRenderer.end();
        }
        if (defeatedFlights.size == 0) return;
        batch.begin();
        for (DefeatedBodyFlight flight : defeatedFlights) flight.render(batch);
        batch.end();
    }

    public void dispose() {
        // Live bodies still belong to EntityWorld; devoured bodies were removed for the whip.
        for (SeparatedSoul soul : souls) if (soul.isDevoured()) soul.enemy.free();
        souls.clear();
        fearDeaths.clear();
        bursts.clear();
        soulRenderer.dispose();
        for (DefeatedBodyFlight flight : defeatedFlights) flight.enemy.free();
        defeatedFlights.clear();
    }
}
