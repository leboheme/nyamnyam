package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

/** Tracks a creature’s combat reactions, impact sources and defeat. */
public final class RuntimeCombatComponent implements RuntimeComponent {
    private final boolean defeatable;
    private boolean active = true;
    private boolean defeatRequested;
    private RuntimeActor lastAttacker;
    private Runnable onHurt;
    private Runnable onDefeat;
    private float secondsSinceDamage = Float.POSITIVE_INFINITY;

    public RuntimeCombatComponent(boolean defeatable) {
        this.defeatable = defeatable;
    }

    public boolean isActive() { return active && !defeatRequested; }
    public RuntimeActor getLastAttacker() { return lastAttacker; }
    public float getSecondsSinceDamage() { return secondsSinceDamage; }

    /** Binds the creature's transitions for accepted nonlethal damage and defeat. */
    public void setReactions(Runnable onHurt, Runnable onDefeat) {
        this.onHurt = onHurt;
        this.onDefeat = onDefeat;
    }

    @Override public void update(float deltaTime, RuntimeActor actor) {
        secondsSinceDamage += deltaTime;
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
        onHurt = null;
        onDefeat = null;
        defeatRequested = false;
    }
}
