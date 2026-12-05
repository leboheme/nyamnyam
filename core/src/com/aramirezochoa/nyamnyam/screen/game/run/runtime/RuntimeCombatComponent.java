package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

/** Tracks a creature's health in half-teeth and its most recent accepted hit. */
public final class RuntimeCombatComponent implements RuntimeComponent {
    private final int maxHealthHalves;
    private final boolean infiniteHealth;
    private int healthHalves;
    private boolean active = true;
    private boolean defeatRequested;
    private RuntimeActor lastAttacker;
    private float secondsSinceDamage = Float.POSITIVE_INFINITY;

    public RuntimeCombatComponent(int maxHealthHalves) {
        this(maxHealthHalves, false);
        if (maxHealthHalves <= 0) throw new IllegalArgumentException("Health must be positive");
    }

    private RuntimeCombatComponent(int maxHealthHalves, boolean infiniteHealth) {
        this.maxHealthHalves = maxHealthHalves;
        this.infiniteHealth = infiniteHealth;
        healthHalves = maxHealthHalves;
    }

    public static RuntimeCombatComponent infiniteHealth() {
        return new RuntimeCombatComponent(0, true);
    }

    public boolean isActive() { return active; }
    public boolean hasInfiniteHealth() { return infiniteHealth; }
    public int getMaxHealthHalves() { return maxHealthHalves; }
    public int getHealthHalves() { return healthHalves; }
    public RuntimeActor getLastAttacker() { return lastAttacker; }
    public float getSecondsSinceDamage() { return secondsSinceDamage; }

    @Override public void update(float deltaTime, RuntimeActor actor) {
        secondsSinceDamage += deltaTime;
    }

    boolean receiveDamage(RuntimeActor attacker, int damageHalves) {
        if (!active || defeatRequested || damageHalves <= 0) return false;
        lastAttacker = attacker;
        secondsSinceDamage = 0;
        if (!infiniteHealth) {
            healthHalves = Math.max(0, healthHalves - damageHalves);
            if (healthHalves == 0) defeatRequested = true;
        }
        return true;
    }

    public boolean requestDefeat(RuntimeActor attacker) {
        if (!active || defeatRequested || infiniteHealth) return false;
        lastAttacker = attacker;
        healthHalves = 0;
        defeatRequested = true;
        return true;
    }

    public boolean consumeDefeatRequest() {
        if (!defeatRequested) return false;
        defeatRequested = false;
        active = false;
        return true;
    }

    @Override public void dispose() {
        active = false;
        lastAttacker = null;
        defeatRequested = false;
    }
}
