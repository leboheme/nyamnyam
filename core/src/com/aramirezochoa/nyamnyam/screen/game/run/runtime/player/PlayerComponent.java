package com.aramirezochoa.nyamnyam.screen.game.run.runtime.player;

import com.aramirezochoa.nyamnyam.screen.game.run.CharacterStats.Stat;
import com.aramirezochoa.nyamnyam.screen.game.run.CharacterStats;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Actor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.ProjectileReceiver;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RoomSimulationContext;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.projectile.ProjectileComponent;

/** Marks the player actor in an area. */
public final class PlayerComponent implements ProjectileReceiver {
    private final CharacterStats stats;
    private float invulnerability;
    private boolean defeated;

    public PlayerComponent(CharacterStats stats) {
        this.stats = stats;
    }

    @Override public void update(float deltaTime, Actor actor) {
        invulnerability = Math.max(0, invulnerability - deltaTime);
    }

    @Override public boolean onProjectileHit(Actor owner, Actor projectile) {
        ProjectileComponent shot = projectile.getComponent(ProjectileComponent.class);
        return RoomSimulationContext.currentCombat().hit(projectile, owner, shot.getDamageHalves());
    }

    public boolean canReceiveHit() { return !defeated && invulnerability <= 0; }
    public void protect(float seconds) { invulnerability = seconds; }
    public boolean isDefeated() { return defeated; }
    public void defeat() { defeated = true; }
    public float getStat(Stat stat) { return stats.get(stat); }
}
