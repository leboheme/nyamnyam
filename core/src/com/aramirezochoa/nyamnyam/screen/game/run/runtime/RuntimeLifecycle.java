package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

/** Lifecycle flags shared by JSON objects and consumed by their container. */
public final class RuntimeLifecycle {
    private boolean active = true;
    private boolean removalRequested;

    public boolean isActive() { return active; }
    public boolean isRemovalRequested() { return removalRequested; }
    public void deactivate() { active = false; }
    public void requestRemoval() { removalRequested = true; active = false; }
    public void reset() {
        active = true;
        removalRequested = false;
    }
}
