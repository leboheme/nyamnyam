package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.Array;

/** Any participant in a scene. Capabilities are optional components. */
public class RuntimeActor {
    private long id;
    private RuntimeRenderer renderer;
    private final Array<RuntimeComponent> components = new Array<RuntimeComponent>();
    private final RuntimeTransform transform = new RuntimeTransform();
    private final Rectangle previousCollisionBounds = new Rectangle();
    private final RuntimeMotion motion = new RuntimeMotion();
    private final RuntimeCollision collision = new RuntimeCollision();
    private final RuntimeLifecycle lifecycle = new RuntimeLifecycle();

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public RuntimeTransform getTransform() { return transform; }
    public RuntimeMotion getMotion() { return motion; }
    /** Releases the current one-way support while keeping lower platforms collidable. */
    public boolean tryDropThroughPlatform() {
        if (!motion.grounded || !motion.groundedOnPlatform) return false;
        motion.droppedPlatformTop = collision.bounds.y;
        motion.grounded = false;
        return true;
    }

    public RuntimeCollision getCollision() { return collision; }
    public Rectangle getPreviousCollisionBounds() { return previousCollisionBounds; }
    public RuntimeLifecycle getLifecycle() { return lifecycle; }
    public RuntimeRenderer getRenderer() { return renderer; }
    public void setRenderer(RuntimeRenderer renderer) { this.renderer = renderer; }
    public Array<RuntimeComponent> getComponents() { return components; }

    public <T extends RuntimeComponent> T addComponent(T component) {
        components.add(component);
        return component;
    }

    public <T extends RuntimeComponent> T getComponent(Class<T> type) {
        for (RuntimeComponent component : components) {
            if (type.isInstance(component)) return type.cast(component);
        }
        return null;
    }

    public void update(float deltaTime) {
        if (!lifecycle.isActive()) return;
        RuntimeIntentComponent intent = getIntentComponent();
        if (intent != null) intent.getIntent().clear();
        for (int i = 0; i < components.size; i++) components.get(i).update(deltaTime, this);
    }

    public void syncCollisionBounds() { collision.update(transform); }

    /** Captures the exact pre-physics bounds used by swept contact systems. */
    public void capturePreviousCollisionBounds() {
        previousCollisionBounds.set(collision.bounds);
    }

    public RuntimeIntentComponent getIntentComponent() {
        return getComponent(RuntimeIntentComponent.class);
    }

    public void render(SpriteBatch batch) {
        if (renderer != null && lifecycle.isActive()) renderer.render(this, batch);
    }

    public void disposeComponents() {
        for (int i = 0; i < components.size; i++) components.get(i).dispose();
        components.clear();
    }
}
