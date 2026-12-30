package com.aramirezochoa.nyamnyam.screen.game.run.runtime.player;

import com.aramirezochoa.nyamnyam.screen.game.run.CharacterStats.Stat;
import com.aramirezochoa.nyamnyam.screen.game.run.CharacterStats;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Actor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.DamageType;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Health;
import com.aramirezochoa.nyamnyam.screen.game.run.RunSurvivalService;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.NYAM_FULL_TOOTH_THRESHOLD;

/** Marks the player actor in an area. */
public final class PlayerComponent implements Health {
    private final CharacterStats stats;
    private final RunSurvivalService survival;
    private float invulnerability;
    private boolean defeated;

    public PlayerComponent(CharacterStats stats, RunSurvivalService survival) {
        this.survival = survival;
        this.stats = stats;
    }

    @Override public void update(float deltaTime, Actor actor) {
        invulnerability = Math.max(0, invulnerability - deltaTime);
    }

    @Override public boolean receiveDamage(Actor owner, Actor source, DamageType type, float damage) {
        if (!Float.isFinite(damage) || damage <= 0) return false;
        return survival.hit(owner, damage >= NYAM_FULL_TOOTH_THRESHOLD ? 2 : 1);
    }

    public boolean canReceiveHit() { return !defeated && invulnerability <= 0; }
    public void protect(float seconds) { invulnerability = seconds; }
    public boolean isDefeated() { return defeated; }
    public void defeat() { defeated = true; }
    public float getStat(Stat stat) { return stats.get(stat); }
}
