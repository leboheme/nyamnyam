package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

/** Combat participation for a runtime actor, independent of legacy Avatar bodies. */
public final class RuntimeCombatComponent implements RuntimeComponent {
    private boolean active = true;
    private boolean stunned;
    private boolean defeatRequested;
    private RuntimeActor lastAttacker;

    public boolean isActive() { return active; }
    public boolean isStunned() { return stunned; }
    public void setActive(boolean active) { this.active = active; }
    public boolean wasDefeatRequested() { return defeatRequested; }
    public RuntimeActor getLastAttacker() { return lastAttacker; }

    public boolean receiveHit(RuntimeActor attacker) {
        if (!active || defeatRequested) return false;
        lastAttacker = attacker;
        defeatRequested = true;
        return true;
    }

    public boolean receiveBubbleHit(RuntimeActor attacker) {
        if (!active || defeatRequested) return false;
        lastAttacker = attacker;
        if (stunned) defeatRequested = true;
        else stunned = true;
        return true;
    }

    public boolean consumeDefeatRequest() {
        if (!defeatRequested) return false;
        defeatRequested = false;
        return true;
    }

    @Override public void dispose() {
        active = false;
        stunned = false;
        lastAttacker = null;
        defeatRequested = false;
    }
}
