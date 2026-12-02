package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.badlogic.gdx.graphics.g2d.SpriteBatch;

/** Optional presentation owned by a JSON runtime object. */
public interface RuntimeRenderer {
    void render(RuntimeObject object, SpriteBatch batch);
}
