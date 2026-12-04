package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.aramirezochoa.nyamnyam.screen.game.core.entity.avatar.types.DirectionType;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.Array;

/** Nyam presentation derived from resolved motion, with no gameplay decisions. */
public final class RuntimePlayerRenderer implements RuntimeRenderer, RuntimeComponent {
    private static final float FRAME_SECONDS = 0.1f;
    private final Frames[] animations = new Frames[5];
    private int currentAnimation = -1;
    private float elapsed;
    private float presentationTime;

    public RuntimePlayerRenderer(TextureAtlas atlas) {
        String[] names = { "NYAM_STAND", "NYAM_WALK", "NYAM_JUMP", "NYAM_FALL", "NYAM_DEAD" };
        for (int i = 0; i < names.length; i++) {
            Array<TextureAtlas.AtlasRegion> regions = atlas.findRegions(names[i]);
            if (regions.size == 0) throw new IllegalStateException("Missing player animation: " + names[i]);
            Frames frames = new Frames(regions.size);
            animations[i] = frames;
            for (TextureAtlas.AtlasRegion region : regions) {
                frames.right.add(new TextureRegion(region));
                TextureRegion mirrored = new TextureRegion(region);
                mirrored.flip(true, false);
                frames.left.add(mirrored);
            }
        }
    }

    @Override public void update(float deltaTime, RuntimeActor actor) {
        elapsed += deltaTime;
        presentationTime += deltaTime;
    }

    @Override public void render(RuntimeActor actor, SpriteBatch batch) {
        RuntimePlayerComponent player = actor.getComponent(RuntimePlayerComponent.class);
        if (!player.isDefeated() && !player.canReceiveHit()
                && ((int) (presentationTime / FRAME_SECONDS) & 1) != 0) return;
        int animation = player.isDefeated() ? 4 : animationFor(actor.getMotion());
        if (animation != currentAnimation) {
            currentAnimation = animation;
            elapsed = 0;
        }
        Frames selected = animations[animation];
        Array<TextureRegion> frames = actor.getIntentComponent().getIntent().facing == DirectionType.LEFT
                ? selected.left : selected.right;
        int frameNumber = (int) (elapsed / FRAME_SECONDS);
        int index = animation == 0 || animation == 1
                ? frameNumber % frames.size : Math.min(frames.size - 1, frameNumber);
        TextureRegion frame = frames.get(index);
        RuntimeTransform transform = actor.getTransform();
        batch.draw(frame, transform.position.x - (frame.getRegionWidth() - transform.size.x) / 2,
                transform.position.y, frame.getRegionWidth(), frame.getRegionHeight());
    }

    private int animationFor(RuntimeMotion motion) {
        if (!motion.grounded) return motion.velocity.y > 0 ? 2 : 3;
        return Math.abs(motion.velocity.x) > 1 ? 1 : 0;
    }

    private static final class Frames {
        private final Array<TextureRegion> right;
        private final Array<TextureRegion> left;

        private Frames(int size) {
            right = new Array<TextureRegion>(size);
            left = new Array<TextureRegion>(size);
        }
    }
}
