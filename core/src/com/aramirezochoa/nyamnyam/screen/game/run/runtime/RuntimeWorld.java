package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.aramirezochoa.nyamnyam.screen.game.room.RoomInstance;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.utils.Array;

/** Owns runtime actors for one area and applies their common lifecycle. */
public final class RuntimeWorld {
    private final Array<RuntimeActor> actors = new Array<RuntimeActor>();
    final RoomInstance room;
    private long nextId;

    public RuntimeWorld(RoomInstance room) { this.room = room; }

    public <T extends RuntimeActor> T add(T actor) {
        if (actor.world != null) throw new IllegalArgumentException("Actor already belongs to a world");
        actor.setId(nextId++);
        actor.world = this;
        actors.add(actor);
        return actor;
    }

    /** Move an existing actor between areas without resetting its identity or components. */
    public void transferTo(RuntimeActor actor, RuntimeWorld destination) {
        if (!actors.removeValue(actor, true)) throw new IllegalArgumentException("Actor is not in this world");
        actor.world = destination;
        destination.actors.add(actor);
    }

    public Array<RuntimeActor> getActors() { return actors; }

    boolean supportsAirJump(RuntimeActor actor) {
        RuntimeTransform transform = actor.getTransform();
        return room.supportsAirJump(transform.position.x, transform.position.y,
                transform.size.x, transform.size.y);
    }

    public boolean hasUnresolvedCombat() {
        for (RuntimeActor actor : actors) {
            RuntimeCombatComponent combat = actor.getComponent(RuntimeCombatComponent.class);
            if (combat != null && combat.isActive()) return true;
        }
        return false;
    }

    public void update(float deltaTime) {
        for (int i = 0; i < actors.size; i++) {
            RuntimeActor actor = actors.get(i);
            if (actor.getLifecycle().isActive()) actor.update(deltaTime);
        }
    }

    public void cleanup() {
        removeRequested();
    }

    public void render(SpriteBatch batch, RuntimePortalSystem portals) {
        if (actors.size == 0) return;
        batch.begin();
        for (int i = 0; i < actors.size; i++) portals.renderActor(actors.get(i), batch);
        batch.end();
    }

    public void remove(RuntimeActor actor) { actor.getLifecycle().requestRemoval(); }

    public void clear() {
        for (int i = 0; i < actors.size; i++) {
            actors.get(i).disposeComponents();
            actors.get(i).getLifecycle().requestRemoval();
            actors.get(i).world = null;
        }
        actors.clear();
    }

    private void removeRequested() {
        for (int i = actors.size - 1; i >= 0; i--) {
            if (actors.get(i).getLifecycle().isRemovalRequested()) {
                actors.get(i).disposeComponents();
                actors.get(i).world = null;
                actors.removeIndex(i);
            }
        }
    }
}
