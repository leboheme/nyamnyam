package com.aramirezochoa.nyamnyam.screen.game.run.runtime.effect;

import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Actor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.ActorComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Motion;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Renderer;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Transform;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.*;

/** A defeated creature's visual flight and grounded fade. */
public final class DefeatedBody implements ActorComponent, Renderer {
    private final TextureRegion airborne;
    private final TextureRegion dead;
    private final boolean facingLeft;
    private float horizontalSpeed;
    private boolean landed;
    private float fadeElapsed;

    DefeatedBody(TextureRegion airborne, TextureRegion dead,
                               boolean facingLeft, float horizontalSpeed) {
        this.airborne = airborne;
        this.dead = dead;
        this.facingLeft = facingLeft;
        this.horizontalSpeed = horizontalSpeed;
    }

    @Override public void update(float deltaTime, Actor actor) {
        Motion motion = actor.getMotion();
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

    @Override public void render(Actor actor, SpriteBatch batch) {
        TextureRegion frame = landed && dead != null ? dead : airborne;
        Transform body = actor.getTransform();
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
