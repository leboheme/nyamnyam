package com.aramirezochoa.nyamnyam.screen.game.run;

import com.aramirezochoa.nyamnyam.media.MediaManager;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.avatar.enemy.Enemy;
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
    private final Array<DefeatedEnemyFlight> defeatedFlights = new Array<DefeatedEnemyFlight>();

    private final Array<EnemySoul> souls = new Array<EnemySoul>();
    private final ShapeRenderer soulRenderer = new ShapeRenderer();

    public RunCombatService(AreaRuntime context) {
        this.context = context;
    }

    /** A valid body impact extracts its soul, or restores an already separated soul. */
    public boolean hit(Projectile attack, Enemy enemy) {
        if (!enemy.isCollisionActive() || attack.isInPortalTransit() || enemy.isBoss() || !attack.registerImpact(enemy.getId())) return false;
        context.getMediaManager().playSound(MediaManager.SOUND_HIT_PROJECTILE);
        EnemySoul existing = findSoul(enemy);
        if (existing != null) {
            souls.removeValue(existing, true);
            enemy.restoreSoul();
        } else {
            float direction = attack.getLookingAt() == DirectionType.LEFT ? -1 : 1;
            enemy.separateSoul();
            // A small recoil uses the same terrain clearance as the soul, without teleporting through tiles.
            float distance = direction * context.getCollisionWorld().getTileSize() * SOUL_BODY_PUSH_TILES;
            int steps = Math.max(1, (int) Math.ceil(Math.abs(distance)));
            for (int i = 0; i < steps; i++) {
                if (!context.getBubbleTerrain().canOccupy(enemy.position.x + distance / steps,
                        enemy.position.y, enemy.dimension.x, enemy.dimension.y)) break;
                enemy.setPosition(enemy.position.x + distance / steps, enemy.position.y);
            }
            souls.add(new EnemySoul(enemy, direction, context.getCollisionWorld().getTileSize(),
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
        for (int i = souls.size - 1; i >= 0; i--) {
            EnemySoul soul = souls.get(i);
            if (soul.isDevoured()) {
                defeat(soul.enemy);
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

    private EnemySoul findSoul(Enemy enemy) {
        for (EnemySoul soul : souls) if (soul.enemy == enemy) return soul;
        return null;
    }

    public void defeat(Enemy enemy) {
        for (DefeatedEnemyFlight flight : defeatedFlights) if (flight.enemy == enemy) return;
        EnemySoul soul = findSoul(enemy);
        if (soul == null || !soul.isDevoured()) rewardDefeat(enemy);
        if (soul != null) souls.removeValue(soul, true);
        launchDefeatedEnemy(enemy);
    }

    private void rewardDefeat(Enemy enemy) {
        context.getMediaManager().playSound(MediaManager.SOUND_HIT_PROJECTILE);
        context.getDropService().onDefeat(enemy);
    }

    private void launchDefeatedEnemy(Enemy enemy) {
        enemy.restoreSoul();
        float direction = context.getMainAvatar() == null || enemy.position.x >= context.getMainAvatar().position.x
                ? 1 : -1;
        defeatedFlights.add(new DefeatedEnemyFlight(enemy, direction, context.getCollisionWorld()));
    }

    public void update(float deltaTime) {
        // Projectile impacts have already resolved. Contact wins over timeout in this phase.
        MainAvatar player = context.getMainAvatar();
        for (int i = souls.size - 1; i >= 0; i--) {
            EnemySoul soul = souls.get(i);
            if (soul.isDevoured()) {
                if (soul.updateWhip(deltaTime)) {
                    souls.removeIndex(i);
                    launchDefeatedEnemy(soul.enemy);
                }
                continue;
            }
            soul.update(deltaTime);
            if (!context.getToothHealth().isDefeated() && player != null
                    && player.isCollisionActive() && player.box.overlaps(soul.bounds)) {
                soul.devour();
                rewardDefeat(soul.enemy);
                // Remove the dangerous body immediately; the visual tether owns the short delay.
                soul.enemy.beginDefeatedFlight();
            } else if (soul.isExpired()) {
                soul.enemy.restoreSoul();
                souls.removeIndex(i);
            }
        }
        for (int i = defeatedFlights.size - 1; i >= 0; i--) {
            DefeatedEnemyFlight flight = defeatedFlights.get(i);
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
    private void onDefeatedEnemyLanded(DefeatedEnemyFlight flight) {
        flight.startDeathFade();
    }

    public boolean hasUnresolvedDefeatedEnemies() { return defeatedFlights.size > 0 || souls.size > 0; }

    public void render(Batch batch) {
        for (EnemySoul soul : souls) if (soul.isDevoured()) soul.enemy.render(batch);
        if (souls.size > 0) {
            soulRenderer.setProjectionMatrix(batch.getProjectionMatrix());
            soulRenderer.begin(ShapeRenderer.ShapeType.Filled);
            for (EnemySoul soul : souls) soul.render(soulRenderer);
            soulRenderer.end();
        }
        if (defeatedFlights.size == 0) return;
        batch.begin();
        for (DefeatedEnemyFlight flight : defeatedFlights) flight.render(batch);
        batch.end();
    }

    public void dispose() {
        // Live bodies still belong to EntityWorld; devoured bodies were removed for the whip.
        for (EnemySoul soul : souls) if (soul.isDevoured()) soul.enemy.free();
        souls.clear();
        soulRenderer.dispose();
        for (DefeatedEnemyFlight flight : defeatedFlights) flight.enemy.free();
        defeatedFlights.clear();
    }
}
