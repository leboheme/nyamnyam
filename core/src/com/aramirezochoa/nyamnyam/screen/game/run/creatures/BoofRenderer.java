package com.aramirezochoa.nyamnyam.screen.game.run.creatures;

import com.aramirezochoa.nyamnyam.screen.game.run.actor.DirectionType;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeActor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeRenderer;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeTransform;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.graphics.g2d.TextureRegion;

/** Animates Boof's legacy walk and pause poses from its patrol intent. */
final class BoofRenderer implements RuntimeComponent, RuntimeRenderer {
    private final TextureRegion stand;
    private final Animation<TextureAtlas.AtlasRegion> walk;
    private final Animation<TextureAtlas.AtlasRegion> think;
    private Animation<TextureAtlas.AtlasRegion> current;
    private float elapsed;

    BoofRenderer(TextureAtlas atlas) {
        stand = atlas.findRegion("BOOF_STAND");
        walk = new Animation<>(0.1f, atlas.findRegions("BOOF_WALK"), Animation.PlayMode.LOOP);
        think = new Animation<>(0.1f, atlas.findRegions("BOOF_THINK"));
    }

    @Override public void update(float deltaTime, RuntimeActor actor) {
        Animation<TextureAtlas.AtlasRegion> next = null;
        if (actor.getMotion().grounded
                && actor.getComponent(RuntimeFSMCreatureController.class).is(CreatureAction.PATROL)) {
            next = actor.getIntentComponent().getIntent().horizontal == 0 ? think : walk;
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
        float width = left ? -body.size.x : body.size.x;
        float x = left ? body.position.x + body.size.x : body.position.x;
        batch.draw(frame, x, body.position.y, width, body.size.y);
    }
}
