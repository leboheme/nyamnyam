package com.aramirezochoa.nyamnyam.screen.game.run.creatures;

import static com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeSpriteRenderer.damageOffsetX;

import com.aramirezochoa.nyamnyam.screen.game.run.actor.DirectionType;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeActor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeRenderer;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeTransform;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.graphics.g2d.TextureRegion;

/** Animates Boof's legacy poses from its current action and motion. */
final class BoofRenderer implements RuntimeComponent, RuntimeRenderer {
    private static final float SPRITE_SIZE = 1f;
    private final TextureRegion stand;
    private final Animation<TextureAtlas.AtlasRegion> walk;
    private final Animation<TextureAtlas.AtlasRegion> think;
    private final Animation<TextureAtlas.AtlasRegion> jump;
    private final Animation<TextureAtlas.AtlasRegion> fall;
    private Animation<TextureAtlas.AtlasRegion> current;
    private float elapsed;

    BoofRenderer(TextureAtlas atlas) {
        stand = atlas.findRegion("BOOF_STAND");
        walk = new Animation<>(0.1f, atlas.findRegions("BOOF_WALK"), Animation.PlayMode.LOOP);
        think = new Animation<>(0.1f, atlas.findRegions("BOOF_THINK"));
        jump = new Animation<>(0.075f, atlas.findRegions("BOOF_JUMP"));
        fall = new Animation<>(0.075f, atlas.findRegions("BOOF_FALL"));
    }

    @Override public void update(float deltaTime, RuntimeActor actor) {
        Animation<TextureAtlas.AtlasRegion> next = null;
        CreatureAction action = actor.getComponent(RuntimeFSMCreatureController.class).currentKey();
        if (action == CreatureAction.HOP) {
            next = actor.getMotion().velocity.y > 0 ? jump : fall;
        } else if (action == CreatureAction.DROP) {
            next = fall;
        } else if (action == CreatureAction.THINK) {
            next = think;
        } else if ((action == CreatureAction.PATROL || action == CreatureAction.CHASE) && actor.getMotion().grounded) {
            if (actor.getIntentComponent().getIntent().horizontal != 0) next = walk;
        }
        if (next != current) {
            current = next;
            elapsed = 0;
        } else {
            elapsed += deltaTime;
        }
    }

    @Override public void render(RuntimeActor actor, SpriteBatch batch) {
        TextureRegion frame = current == null ? stand : current.getKeyFrame(elapsed);
        RuntimeTransform body = actor.getTransform();
        boolean left = actor.getIntentComponent().getIntent().facing == DirectionType.LEFT;
        float x = body.position.x + damageOffsetX(actor) + (body.size.x - SPRITE_SIZE) / 2;
        if (left) x += SPRITE_SIZE;
        batch.draw(frame, x, body.position.y, left ? -SPRITE_SIZE : SPRITE_SIZE, SPRITE_SIZE);
    }
}
