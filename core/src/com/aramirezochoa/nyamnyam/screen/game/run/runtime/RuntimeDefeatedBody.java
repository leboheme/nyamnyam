package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.aramirezochoa.nyamnyam.screen.game.run.actor.DirectionType;
import com.aramirezochoa.nyamnyam.screen.game.run.creatures.RuntimeCreatureComponent;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.graphics.g2d.TextureRegion;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.*;

/** A defeated creature's visual flight and grounded fade. */
public final class RuntimeDefeatedBody implements RuntimeComponent, RuntimeRenderer {
    private final TextureRegion airborne;
    private final TextureRegion dead;
    private final boolean facingLeft;
    private float horizontalSpeed;
    private boolean landed;
    private float fadeElapsed;

    private RuntimeDefeatedBody(TextureRegion airborne, TextureRegion dead,
                               boolean facingLeft, float horizontalSpeed) {
        this.airborne = airborne;
        this.dead = dead;
        this.facingLeft = facingLeft;
        this.horizontalSpeed = horizontalSpeed;
    }

    /** Copies presentation and geometry into a visual actor that only collides with terrain. */
    public static void addTo(RuntimeWorld world, RuntimeActor defeated, RuntimeActor player, TextureAtlas atlas) {
        RuntimeCreatureComponent creature = defeated.getComponent(RuntimeCreatureComponent.class);
        if (creature == null) return;

        String species = creature.getType().name();
        TextureRegion airborne = atlas.findRegion(species + "_STAND");
        if (airborne == null) return;
        TextureRegion dead = atlas.findRegion(species + "_DEAD");
        RuntimeIntentComponent control = defeated.getIntentComponent();
        boolean facingLeft = control != null && control.getIntent().facing == DirectionType.LEFT;
        RuntimeTransform source = defeated.getTransform();
        float direction = player == null || source.position.x >= player.getTransform().position.x ? 1 : -1;
        float speed = direction * DEFEAT_BODY_HORIZONTAL_SPEED;
        RuntimeActor actor = new RuntimeActor();
        actor.getTransform().set(source.position.x, source.position.y, source.size.x, source.size.y);
        actor.getCollision().terrainOnly = true;
        actor.getMotion().acceleration.y = -DEFEAT_BODY_GRAVITY;
        actor.getMotion().inheritVelocity(speed, DEFEAT_BODY_UPWARD_SPEED);
        actor.setRenderer(actor.addComponent(new RuntimeDefeatedBody(airborne, dead, facingLeft, speed)));
        actor.syncCollisionBounds();
        world.add(actor);
    }

    @Override public void update(float deltaTime, RuntimeActor actor) {
        RuntimeMotion motion = actor.getMotion();
        if (!landed && motion.grounded) {
            landed = true;
            motion.clear();
            actor.getCollision().active = false;
            actor.getTransform().rotation = dead == null ? 90f : 0f;
            return;
        }

        if (landed) {
            fadeElapsed += deltaTime;
            if (fadeElapsed >= DEFEAT_BODY_FADE_SECONDS) actor.getLifecycle().requestRemoval();
        } else {
            if (motion.velocity.x == 0) {
                horizontalSpeed *= -DROP_ROOM_RESTITUTION;
                motion.setMovementX(horizontalSpeed);
            }
            actor.getTransform().rotation -= Math.signum(horizontalSpeed) * DEFEAT_BODY_SPIN_DEGREES_PER_SECOND * deltaTime;
        }
    }

    @Override public void render(RuntimeActor actor, SpriteBatch batch) {
        TextureRegion frame = landed && dead != null ? dead : airborne;
        RuntimeTransform body = actor.getTransform();
        float width = body.size.x;
        float height = body.size.y;
        float y = body.position.y + (landed && dead == null ? (width - height) / 2 : 0);
        float previousColor = batch.getPackedColor();
        if (landed) {
            var color = batch.getColor();
            batch.setColor(color.r, color.g, color.b, color.a * (1 - fadeElapsed / DEFEAT_BODY_FADE_SECONDS));
        }
        batch.draw(frame, body.position.x, y, width / 2, height / 2,
                width, height, facingLeft ? -1 : 1, 1, body.rotation);
        batch.setPackedColor(previousColor);
    }
}
