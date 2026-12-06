package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.DoublePredicate;

/** Tracks creature health and the sources of accepted hits and disturbances. */
public final class RuntimeCombatComponent implements RuntimeComponent {
    private final int maxHealthHalves;
    private final boolean infiniteHealth;
    private int healthHalves;
    private int lives;
    private boolean active = true;
    private boolean defeatRequested;
    private RuntimeActor lastAttacker;
    private RuntimeActor lastDisturber;
    private Consumer<RuntimeActor> onDisturbed;
    private DoublePredicate onStun;
    private BooleanSupplier stunned;
    private Runnable onHurt;
    private Runnable onDefeat;
    private float secondsSinceDamage = Float.POSITIVE_INFINITY;

    public RuntimeCombatComponent(int maxHealthHalves, int lives) {
        this(maxHealthHalves, lives, false);
        if (maxHealthHalves <= 0 || lives <= 0) throw new IllegalArgumentException("Health and lives must be positive");
    }

    private RuntimeCombatComponent(int maxHealthHalves, int lives, boolean infiniteHealth) {
        this.maxHealthHalves = maxHealthHalves;
        this.infiniteHealth = infiniteHealth;
        healthHalves = maxHealthHalves;
        this.lives = lives;
    }

    public static RuntimeCombatComponent infiniteHealth() {
        return new RuntimeCombatComponent(0, Integer.MAX_VALUE, true);
    }

    public boolean isActive() { return active; }
    public boolean hasInfiniteHealth() { return infiniteHealth; }
    public int getMaxHealthHalves() { return maxHealthHalves; }
    public int getHealthHalves() { return healthHalves; }
    int getLives() { return lives; }
    public RuntimeActor getLastAttacker() { return lastAttacker; }
    public RuntimeActor getLastDisturber() { return lastDisturber; }
    public float getSecondsSinceDamage() { return secondsSinceDamage; }

    /** Binds the creature's transitions for accepted nonlethal damage and defeat. */
    public void setReactions(Runnable onHurt, Runnable onDefeat) {
        this.onHurt = onHurt;
        this.onDefeat = onDefeat;
    }

    @Override public void update(float deltaTime, RuntimeActor actor) {
        secondsSinceDamage += deltaTime;
    }

    /** Sets the creature behavior consulted when another actor disturbs it. */
    public void onDisturbed(Consumer<RuntimeActor> reaction) { onDisturbed = reaction; }

    boolean receiveDisturbance(RuntimeActor source) {
        if (!active || defeatRequested) return false;
        lastDisturber = source;
        if (onDisturbed != null) onDisturbed.accept(source);
        return true;
    }

    /** Binds the FSM transition and state query for explicit stun effects. */
    public void setStunReaction(DoublePredicate onStun, BooleanSupplier stunned) {
        this.onStun = onStun;
        this.stunned = stunned;
    }

    public boolean isStunned() { return stunned != null && stunned.getAsBoolean(); }

    boolean receiveStun(float seconds) {
        return active && !defeatRequested && onStun != null && onStun.test(seconds);
    }

    boolean receiveDamage(RuntimeActor attacker, int damageHalves) {
        if (!active || defeatRequested || damageHalves < 0) return false;
        lastAttacker = attacker;
        secondsSinceDamage = 0;
        if (!infiniteHealth) {
            healthHalves = Math.max(0, healthHalves - damageHalves);
            if (healthHalves == 0) return loseLife(attacker);
        }
        if (onHurt != null) onHurt.run();
        return true;
    }

    /** Consumes one life from any source and requests defeat if no lives remain. */
    boolean loseLife(RuntimeActor source) {
        if (!active || defeatRequested || infiniteHealth) return false;
        lastAttacker = source;
        if (--lives == 0) return requestDefeat(source);
        healthHalves = maxHealthHalves;
        return true;
    }

    public boolean requestDefeat(RuntimeActor attacker) {
        if (!active || defeatRequested || infiniteHealth) return false;
        lastAttacker = attacker;
        healthHalves = 0;
        lives = 0;
        defeatRequested = true;
        if (onDefeat != null) onDefeat.run();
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
        lastDisturber = null;
        onDisturbed = null;
        onStun = null;
        stunned = null;
        onHurt = null;
        onDefeat = null;
        defeatRequested = false;
    }
}
