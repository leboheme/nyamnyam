package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.Array;

/** Any participant in a scene. Capabilities are optional components. */
public class Actor {
    private long id;
    private Renderer renderer;
    private final Array<ActorComponent> components = new Array<ActorComponent>();
    private final Transform transform = new Transform();
    private final Rectangle previousCollisionBounds = new Rectangle();
    private final Motion motion = new Motion();
    private final ActorCollision collision = new ActorCollision();
    private final Lifecycle lifecycle = new Lifecycle();

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public Transform getTransform() { return transform; }
    public Motion getMotion() { return motion; }
    /** Releases the current one-way support while keeping lower platforms collidable. */
    public boolean tryDropThroughPlatform() {
        if (!motion.grounded || !motion.groundedOnPlatform) return false;
        motion.droppedPlatformTop = collision.bounds.y;
        motion.grounded = false;
        return true;
    }

    public ActorCollision getCollision() { return collision; }
    public Rectangle getPreviousCollisionBounds() { return previousCollisionBounds; }
    public Lifecycle getLifecycle() { return lifecycle; }
    public Renderer getRenderer() { return renderer; }
    public void setRenderer(Renderer renderer) { this.renderer = renderer; }
    public Array<ActorComponent> getComponents() { return components; }

    public <T extends ActorComponent> T addComponent(T component) {
        components.add(component);
        return component;
    }

    public <T extends ActorComponent> T getComponent(Class<T> type) {
        for (ActorComponent component : components) {
            if (type.isInstance(component)) return type.cast(component);
        }
        return null;
    }

    public void update(float deltaTime) {
        if (!lifecycle.isActive()) return;
        IntentComponent intent = getIntentComponent();
        if (intent != null) intent.getIntent().clear();
        for (int i = 0; i < components.size; i++) components.get(i).update(deltaTime, this);
    }

    public void syncCollisionBounds() { collision.update(transform); }

    /** Captures the exact pre-physics bounds used by swept contact systems. */
    public void capturePreviousCollisionBounds() {
        previousCollisionBounds.set(collision.bounds);
    }

    public IntentComponent getIntentComponent() {
        return getComponent(IntentComponent.class);
    }

    public void render(SpriteBatch batch) {
        if (renderer != null && lifecycle.isActive()) renderer.render(this, batch);
    }

    public void disposeComponents() {
        for (int i = 0; i < components.size; i++) components.get(i).dispose();
        components.clear();
    }
}
