package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.badlogic.gdx.graphics.g2d.SpriteBatch;

/**
 * Base data object for the JSON gameplay runtime.
 *
 * It deliberately has no Entity/Avatar/EntityState dependency. A containing
 * runtime owns update order, physics, contacts and final removal.
 */
public class RuntimeObject {
    private long id;
    private RuntimeRenderer renderer;
    private final RuntimeTransform transform = new RuntimeTransform();
    private final RuntimeMotion motion = new RuntimeMotion();
    private final RuntimeCollision collision = new RuntimeCollision();
    private final RuntimeLifecycle lifecycle = new RuntimeLifecycle();

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public RuntimeTransform getTransform() { return transform; }
    public RuntimeMotion getMotion() { return motion; }
    public RuntimeCollision getCollision() { return collision; }
    public RuntimeLifecycle getLifecycle() { return lifecycle; }
    public RuntimeRenderer getRenderer() { return renderer; }
    public void setRenderer(RuntimeRenderer renderer) { this.renderer = renderer; }

    /** Decision/controller hook. Objects without a controller simply do nothing. */
    public void update(float deltaTime) { }

    public void syncCollisionBounds() { collision.update(transform); }

    public void render(SpriteBatch batch) {
        if (renderer != null && lifecycle.isActive()) renderer.render(this, batch);
    }
}
