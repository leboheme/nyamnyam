package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.aramirezochoa.nyamnyam.Constant;
import com.aramirezochoa.nyamnyam.media.MediaManager;
import com.aramirezochoa.nyamnyam.screen.game.run.BubbleTerrain;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorController;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.DirectionType;
import com.aramirezochoa.nyamnyam.screen.game.run.creatures.RuntimeCreatureComponent;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.*;

/** One Beam's flight, impact and conversion into a physical empty bubble. */
public final class RuntimeBeamController implements ActorController<RuntimeActor> {
    private final RuntimeWorld world;
    private final BubbleTerrain terrain;
    private final TextureAtlas atlas;
    private final MediaManager media;
    private final int direction;
    private final float range;
    private final float damage;
    private final float speed;
    private final boolean fullCharge;
    private final RuntimeBeamRenderer renderer;
    private final Vector2 bubblePosition = new Vector2();
    private RuntimeActor actor;
    private RuntimeProjectileComponent projectile;
    private RuntimeAttackComponent contact;
    private float pendingTime;
    private boolean pending;
    private boolean exploding;
    private float explosionTime;

    public RuntimeBeamController(RuntimeWorld world, BubbleTerrain terrain,
                                 TextureAtlas atlas,
                                 MediaManager media, int direction, float range, float damage, float speed, boolean fullCharge, RuntimeBeamRenderer renderer) {
        this.world = world;
        this.terrain = terrain;
        this.atlas = atlas;
        this.media = media;
        this.direction = direction;
        this.range = range;
        this.damage = damage;
        this.speed = speed;
        this.fullCharge = fullCharge;
        this.renderer = renderer;
    }

    @Override public void init(RuntimeActor actor) {
        this.actor = actor;
        projectile = actor.getComponent(RuntimeProjectileComponent.class);
        contact = actor.addComponent(new RuntimeAttackComponent());
        contact.activate(RuntimeAttackBox.body(), direction < 0 ? DirectionType.LEFT : DirectionType.RIGHT,
                target -> target != projectile.getSource()
                        && target.getComponent(RuntimeCreatureComponent.class) != null,
                1, this::applyImpact);
        if (!terrain.canOccupy(actor.getTransform().position.x, actor.getTransform().position.y,
                actor.getTransform().size.x, actor.getTransform().size.y)) explode();
    }

    @Override public void update(float deltaTime) {
        renderer.update(deltaTime);
        if (exploding) {
            explosionTime += deltaTime;
            if (explosionTime >= Constant.EXPLODE_TIME) world.remove(actor);
            return;
        }
        if (pending) {
            pendingTime += deltaTime;
            if (pendingTime >= BEAM_TO_BUBBLE_DELAY_SECONDS) transform();
            return;
        }

        float remaining = Math.max(0, range - projectile.getTravelledDistance());
        float dx = direction * Math.min(remaining, speed * deltaTime);
        int steps = Math.max(1, (int) Math.ceil(Math.abs(dx) / ROOM_PHYSICS_MAX_MOVEMENT_STEP));
        float stepX = dx / steps;
        for (int i = 0; i < steps; i++) {
            if (contactTarget()) return;
            Rectangle bounds = actor.getCollision().bounds;
            float edgeX = stepX > 0 ? bounds.x + bounds.width - BEAM_TERRAIN_PROBE_WIDTH : bounds.x;
            if (!terrain.canTravel(edgeX, bounds.y, BEAM_TERRAIN_PROBE_WIDTH, bounds.height, stepX, 0)) {
                startTransform();
                return;
            }
            actor.getTransform().position.add(stepX, 0);
            actor.syncCollisionBounds();
            projectile.advance(Math.abs(stepX), deltaTime / steps);
            if (contactTarget()) return;
            if (projectile.getTravelledDistance() >= range - 0.0001f) {
                startTransform();
                return;
            }
        }
    }

    private boolean contactTarget() {
        RuntimeExecutionContext.currentCombat().resolveAttack(actor, contact);
        if (contact.contactCount() == 0) return false;
        media.playSound(MediaManager.SOUND_HIT_PROJECTILE);
        explode();
        return true;
    }

    private boolean applyImpact(RuntimeActor beam, RuntimeActor target) {
        RuntimeActor shooter = projectile.getSource();
        RuntimeActor source = shooter == null ? beam : shooter;
        if (fullCharge && RuntimeBubbleCapture.trap(target, source, atlas)) return true;
        RuntimeWearReceiver wear = target.getComponent(RuntimeWearReceiver.class);
        if (wear != null) wear.receiveWear(target, source, damage);
        return true;
    }

    private void startTransform() {
        pending = true;
        contact.close();
        actor.getMotion().velocity.setZero();
        actor.getCollision().active = false;
        renderer.hide();
    }

    private void transform() {
        float width = Constant.CANDY_DIMENSION.x, height = Constant.CANDY_DIMENSION.y;
        float x = actor.getTransform().position.x + (actor.getTransform().size.x - width) / 2f;
        float y = actor.getTransform().position.y + (actor.getTransform().size.y - height) / 2f;
        boolean fits = terrain.findFreePosition(x, y, width, height,
                BUBBLE_SPAWN_ADJUSTMENT, BUBBLE_SPAWN_ADJUSTMENT, bubblePosition);
        RuntimeActor bubble = RuntimeBubbleFactory.bubble(fits ? bubblePosition.x : x,
                fits ? bubblePosition.y : y, RuntimeBubbleType.NORMAL, atlas, world, terrain);
        bubble.getComponent(RuntimeBubbleMotor.class).getImpulse().set(actor.getMotion().inertia);
        if (!fits) {
            bubble.getComponent(RuntimeBubbleComponent.class).requestBurst(bubble);
        }
        world.add(bubble);
        world.remove(actor);
    }

    private void explode() {
        exploding = true;
        contact.close();
        actor.getMotion().velocity.setZero();
        actor.getCollision().active = false;
        renderer.explode();
    }
}
