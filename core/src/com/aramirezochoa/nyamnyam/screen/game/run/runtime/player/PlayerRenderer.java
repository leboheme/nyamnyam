package com.aramirezochoa.nyamnyam.screen.game.run.runtime.player;

import com.aramirezochoa.nyamnyam.screen.game.run.actor.DirectionType;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Actor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.ActorComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.CombatShape;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Motion;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Renderer;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Transform;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.Array;

/** Nyam presentation derived from resolved motion, with no gameplay decisions. */
public final class PlayerRenderer implements Renderer, ActorComponent {
    private static final float SPRITE_SIZE = 1f;
    private static final float FRAME_SECONDS = 0.1f;
    private static final int FIRE = 5, EAT = 6;
    private static final float FIRE_SECONDS = 0.25f, EAT_SECONDS = 0.5f;
    private final Frames[] animations = new Frames[7];
    private final Texture barPixel;
    private final Texture biteFill;
    private final CombatShape.Placed biteFlash = new CombatShape.Placed();
    private int currentAnimation = -1;
    private float elapsed;
    private float presentationTime;
    private float actionElapsed;
    private int action = -1;

    public PlayerRenderer(TextureAtlas atlas) {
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
        pixel.setColor(0xffffffff);
        pixel.fill();
        barPixel = new Texture(pixel);
        pixel.dispose();
        biteFill = createBiteFill();
    }

    private Texture createBiteFill() {
        int radius = 64;
        Pixmap mask = new Pixmap(radius, radius * 2, Pixmap.Format.RGBA8888);
        try {
            mask.setColor(0xff982fff);
            for (int row = 0; row < mask.getHeight(); row++) {
                float y = (row + 0.5f - radius) / radius;
                int width = Math.round(radius * (float) Math.sqrt(1f - y * y));
                mask.drawLine(0, row, width - 1, row);
            }
            return new Texture(mask);
        } finally {
            mask.dispose();
        }
    }

    @Override public void dispose() {
        biteFill.dispose();
        barPixel.dispose();
    }

    @Override public void update(float deltaTime, Actor actor) {
        elapsed += deltaTime;
        presentationTime += deltaTime;
        actionElapsed += deltaTime;
        if (action == FIRE && actionElapsed >= FIRE_SECONDS || action == EAT && actionElapsed >= EAT_SECONDS)
            action = -1;
    }

    void showShot() { startAction(FIRE); }

    public void showEating() {
        if (action != FIRE) startAction(EAT);
    }

    private void startAction(int pose) {
        action = pose;
        actionElapsed = 0;
    }

    @Override public void render(Actor actor, SpriteBatch batch) {
        PlayerComponent player = actor.getComponent(PlayerComponent.class);
        PlayerBiteController bite = actor.getComponent(PlayerBiteController.class);
        if (!player.isDefeated() && bite != null && bite.placeBiteGesture(biteFlash)) {
            Rectangle bounds = biteFlash.bounds;
            batch.draw(biteFill, bounds.x, bounds.y, bounds.width, bounds.height,
                    0, 0, biteFill.getWidth(), biteFill.getHeight(), biteFlash.left, false);
        }
        if (!player.isDefeated() && !player.canReceiveHit()
                && ((int) (presentationTime / FRAME_SECONDS) & 1) != 0) return;
        PlayerMotor motor = actor.getComponent(PlayerMotor.class);
        int animation = player.isDefeated() ? 4 : action >= 0 ? action
                : motor.isEnteringLowGap() ? 1 : animationFor(actor.getMotion());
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
        Transform transform = actor.getTransform();
        float heightScale = motor.isCrouched() ? 0.5f : 1f;
        float recovery = bite == null ? 0 : bite.recoveryProgress();
        float shake = !player.isDefeated() && recovery > 0
                ? ((int) (presentationTime / 0.04f) % 2 == 0 ? 0.035f : -0.035f) : 0;
        batch.draw(frame, transform.position.x - (SPRITE_SIZE - transform.size.x) / 2 + shake,
                transform.position.y, SPRITE_SIZE, SPRITE_SIZE * heightScale);
        if (!player.isDefeated() && bite != null) {
            Rectangle body = actor.getCollision().bounds;
            float y = transform.position.y + SPRITE_SIZE * heightScale + 0.06f;
            if (recovery > 0) drawTimerBar(batch, body, y, recovery, 1f, 0.6f, 0.18f);
            float active = bite.activeCooldownProgress();
            if (active < 1f) drawTimerBar(batch, body, y + 0.10f, active, 0.35f, 0.75f, 1f);
        }
    }

    private void drawTimerBar(SpriteBatch batch, Rectangle body, float y, float progress,
                              float red, float green, float blue) {
        float packedColor = batch.getPackedColor();
        batch.setColor(red, green, blue, 0.35f);
        batch.draw(barPixel, body.x, y, body.width, 0.07f);
        if (progress > 0) {
            batch.setColor(red, green, blue, 1f);
            batch.draw(barPixel, body.x, y, body.width * progress, 0.07f);
        }
        batch.setPackedColor(packedColor);
    }

    private int animationFor(Motion motion) {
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
