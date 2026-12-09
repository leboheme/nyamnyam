package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.aramirezochoa.nyamnyam.screen.game.run.actor.DirectionType;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.math.Rectangle;

/** Nyam presentation derived from resolved motion, with no gameplay decisions. */
public final class RuntimePlayerRenderer implements RuntimeRenderer, RuntimeComponent {
    private static final float SPRITE_SIZE = 1f;
    private static final float FRAME_SECONDS = 0.1f;
    private static final int FIRE = 5, EAT = 6;
    private static final float FIRE_SECONDS = 0.25f, EAT_SECONDS = 0.5f;
    private final Frames[] animations = new Frames[7];
    private final Texture bitePixel;
    private final Rectangle biteFlash = new Rectangle();
    private int currentAnimation = -1;
    private float elapsed;
    private float presentationTime;
    private float actionElapsed;
    private int action = -1;

    public RuntimePlayerRenderer(TextureAtlas atlas) {
        String[] names = { "NYAM_STAND", "NYAM_WALK", "NYAM_JUMP", "NYAM_FALL", "NYAM_DEAD",
                "NYAM_FIRE", "NYAM_EAT" };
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
        Pixmap pixel = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        pixel.setColor(0xff982fff);
        pixel.fill();
        bitePixel = new Texture(pixel);
        pixel.dispose();
    }

    @Override public void dispose() { bitePixel.dispose(); }

    @Override public void update(float deltaTime, RuntimeActor actor) {
        elapsed += deltaTime;
        presentationTime += deltaTime;
        actionElapsed += deltaTime;
        if (action == FIRE && actionElapsed >= FIRE_SECONDS || action == EAT && actionElapsed >= EAT_SECONDS)
            action = -1;
    }

    void showShot() { startAction(FIRE); }

    void showEating() {
        if (action != FIRE) startAction(EAT);
    }

    private void startAction(int pose) {
        action = pose;
        actionElapsed = 0;
    }

    @Override public void render(RuntimeActor actor, SpriteBatch batch) {
        RuntimePlayerComponent player = actor.getComponent(RuntimePlayerComponent.class);
        RuntimePlayerBiteController bite = actor.getComponent(RuntimePlayerBiteController.class);
        if (!player.isDefeated() && bite != null && bite.copyGestureBounds(biteFlash)) {
            float size = Math.min(biteFlash.width, biteFlash.height);
            batch.draw(bitePixel, biteFlash.x + (biteFlash.width - size) / 2f,
                    biteFlash.y + (biteFlash.height - size) / 2f, size, size);
        }
        if (!player.isDefeated() && !player.canReceiveHit()
                && ((int) (presentationTime / FRAME_SECONDS) & 1) != 0) return;
        int animation = player.isDefeated() ? 4 : action >= 0 ? action : animationFor(actor.getMotion());
        if (animation != currentAnimation) {
            currentAnimation = animation;
            elapsed = 0;
        }
        Frames selected = animations[animation];
        DirectionType facing = actor.getIntentComponent().getIntent().facing;
        Array<TextureRegion> frames = facing == DirectionType.LEFT ? selected.left : selected.right;
        int frameNumber = (int) ((animation == FIRE || animation == EAT ? actionElapsed : elapsed) / FRAME_SECONDS);
        int index = animation == 0 || animation == 1
                ? frameNumber % frames.size : Math.min(frames.size - 1, frameNumber);
        TextureRegion frame = frames.get(index);
        RuntimeTransform transform = actor.getTransform();
        RuntimePlayerMotor motor = actor.getComponent(RuntimePlayerMotor.class);
        float heightScale = motor.isCrouched() ? 0.5f : 1f;
        float recovery = bite == null ? 0 : bite.recoveryProgress();
        float shake = !player.isDefeated() && recovery > 0
                ? ((int) (presentationTime / 0.04f) % 2 == 0 ? 0.035f : -0.035f) : 0;
        batch.draw(frame, transform.position.x - (SPRITE_SIZE - transform.size.x) / 2 + shake,
                transform.position.y, SPRITE_SIZE, SPRITE_SIZE * heightScale);
        float progress = bite == null ? 0 : bite.attackBarProgress();
        if (!player.isDefeated() && progress > 0) {
            Rectangle body = actor.getCollision().bounds;
            float y = transform.position.y + SPRITE_SIZE * heightScale + 0.06f;
            float packedColor = batch.getPackedColor();
            batch.setColor(1f, 1f, 1f, 0.35f);
            batch.draw(bitePixel, body.x, y, body.width, 0.07f);
            batch.setPackedColor(packedColor);
            batch.draw(bitePixel, body.x, y, body.width * progress, 0.07f);
        }
    }

    private int animationFor(RuntimeMotion motion) {
        if (!motion.grounded) return motion.velocity.y > 0 ? 2 : 3;
        return Math.abs(motion.velocity.x) > 0.0625f ? 1 : 0;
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
