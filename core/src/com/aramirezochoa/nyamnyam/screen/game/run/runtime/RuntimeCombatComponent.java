package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.DoublePredicate;

/** Tracks a creature’s combat reactions, impact sources and defeat. */
public final class RuntimeCombatComponent implements RuntimeComponent {
    private final boolean defeatable;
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

    public RuntimeCombatComponent(boolean defeatable) {
        this.defeatable = defeatable;
    }

    public boolean isActive() { return active && !defeatRequested; }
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
        if (!isActive()) return false;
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
        return isActive() && onStun != null && onStun.test(seconds);
    }

    void recordWearImpact() {
        secondsSinceDamage = 0;
    }

    boolean receiveHit(RuntimeActor attacker) {
        if (!isActive()) return false;
        lastAttacker = attacker;
        recordWearImpact();
        if (onHurt != null) onHurt.run();
        return true;
    }

    public boolean requestDefeat(RuntimeActor attacker) {
        if (!isActive() || !defeatable) return false;
        lastAttacker = attacker;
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
