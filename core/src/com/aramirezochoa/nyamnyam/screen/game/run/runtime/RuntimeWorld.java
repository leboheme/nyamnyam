package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.aramirezochoa.nyamnyam.screen.game.run.RoomRole;
import com.aramirezochoa.nyamnyam.screen.game.run.creatures.RuntimeCreatureComponent;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.utils.Array;

/** Owns runtime actors for one area and applies their common lifecycle. */
public final class RuntimeWorld {
    private final Array<RuntimeActor> actors = new Array<RuntimeActor>();
    private long nextId;

    public <T extends RuntimeActor> T add(T actor) {
        actor.setId(nextId++);
        actors.add(actor);
        return actor;
    }

    public Array<RuntimeActor> getActors() { return actors; }

    public boolean hasUnresolvedCombat() {
        for (RuntimeActor actor : actors) {
            RuntimeCombatComponent combat = actor.getComponent(RuntimeCombatComponent.class);
            RuntimeCreatureComponent creature = actor.getComponent(RuntimeCreatureComponent.class);
            if (!actor.getLifecycle().isRemovalRequested() && creature != null && creature.getRoomRole() == RoomRole.ENEMY
                    && combat != null && combat.isActive()) return true;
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
        for (int i = 0; i < actors.size; i++) {
            RuntimeActor actor = actors.get(i);
            if (!portals.isInTransit(actor)) actor.render(batch);
        }
        batch.end();
    }

    public void remove(RuntimeActor actor) { actor.getLifecycle().requestRemoval(); }

    public void clear() {
        for (int i = 0; i < actors.size; i++) {
            actors.get(i).disposeComponents();
            actors.get(i).getLifecycle().requestRemoval();
        }
        actors.clear();
    }

    private void removeRequested() {
        for (int i = actors.size - 1; i >= 0; i--) {
            if (actors.get(i).getLifecycle().isRemovalRequested()) {
                actors.get(i).disposeComponents();
                actors.removeIndex(i);
            }
        }
    }
}
