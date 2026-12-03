package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.badlogic.gdx.graphics.g2d.SpriteBatch;

/** Any participant in a JSON runtime scene. Capabilities are optional components. */
public class RuntimeActor {
    private long id;
    private RuntimeRenderer renderer;
    private RuntimeActorBehavior behavior;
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
    public RuntimeActorBehavior getBehavior() { return behavior; }

    public void setBehavior(RuntimeActorBehavior behavior) {
        this.behavior = behavior;
        if (behavior != null) behavior.init(this);
    }

    public void update(float deltaTime) {
        if (behavior != null && lifecycle.isActive()) behavior.update(deltaTime);
    }

    public void syncCollisionBounds() { collision.update(transform); }

    public void render(SpriteBatch batch) {
        if (renderer != null && lifecycle.isActive()) renderer.render(this, batch);
    }
}
