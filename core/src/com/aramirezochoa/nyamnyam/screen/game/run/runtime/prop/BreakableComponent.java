package com.aramirezochoa.nyamnyam.screen.game.run.runtime.prop;

import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Actor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.DamageType;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Health;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RoomSimulationContext;
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasRegion;
import com.badlogic.gdx.utils.Array;

/** A fixed prop destroyed by an explosion or the equivalent debug action. */
public final class BreakableComponent implements Health {
    private final Runnable onDestroyed;
    private final Array<AtlasRegion> frames;

    BreakableComponent(Runnable onDestroyed, Array<AtlasRegion> frames) {
        this.onDestroyed = onDestroyed;
        this.frames = frames;
    }

    @Override public boolean receiveDamage(Actor owner, Actor source, DamageType type, float damage) {
        return type == DamageType.EXPLOSION && destroy(owner);
    }

    public boolean destroy(Actor owner) {
        if (!owner.getLifecycle().isActive()) return false;
        owner.getLifecycle().requestRemoval();
        onDestroyed.run();
        PropFactory.addBreakVisual(RoomSimulationContext.currentWorld(), owner, frames);
        return true;
    }
}
