package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.aramirezochoa.nyamnyam.screen.game.run.RoomRole;
import com.aramirezochoa.nyamnyam.screen.game.run.creatures.CreatureComponent;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.utils.Array;

/** Owns runtime actors for one area and applies their common lifecycle. */
public final class ActorWorld {
    private final Array<Actor> actors = new Array<Actor>();
    private long nextId;

    public <T extends Actor> T add(T actor) {
        actor.setId(nextId++);
        try {
            for (ActorComponent component : actor.getComponents()) component.onSpawn(actor);
        } catch (RuntimeException error) {
            actor.disposeComponents();
            throw error;
        }
        actors.add(actor);
        return actor;
    }

    public Array<Actor> getActors() { return actors; }

    public boolean hasUnresolvedCombat() {
        for (Actor actor : actors) {
            CombatComponent combat = actor.getComponent(CombatComponent.class);
            CreatureComponent creature = actor.getComponent(CreatureComponent.class);
            if (!actor.getLifecycle().isRemovalRequested() && creature != null && creature.getRoomRole() == RoomRole.ENEMY
                    && combat != null && combat.isActive()) return true;
        }
        return false;
    }

    public void update(float deltaTime) {
        for (int i = 0; i < actors.size; i++) {
            Actor actor = actors.get(i);
            if (actor.getLifecycle().isActive()) actor.update(deltaTime);
        }
    }

    public void cleanup() {
        removeRequested();
    }

    public void render(SpriteBatch batch, PortalSystem portals) {
        if (actors.size == 0) return;
        batch.begin();
        for (int i = 0; i < actors.size; i++) {
            Actor actor = actors.get(i);
            if (!portals.isInTransit(actor)) actor.render(batch);
        }
        batch.end();
    }

    public void remove(Actor actor) { actor.getLifecycle().requestRemoval(); }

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
