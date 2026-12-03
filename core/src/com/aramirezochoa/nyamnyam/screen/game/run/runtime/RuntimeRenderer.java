package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.badlogic.gdx.graphics.g2d.SpriteBatch;

/** Optional presentation component for a JSON runtime actor. */
public interface RuntimeRenderer {
    void render(RuntimeActor actor, SpriteBatch batch);
}
