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
import static com.aramirezochoa.nyamnyam.Constant.WORLD_PIXELS_PER_TILE;

import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.Array;

/** Nyam presentation derived from resolved motion, with no gameplay decisions. */
public final class PlayerRenderer implements Renderer, ActorComponent {
    private static final float SPRITE_SIZE = 1f;
    private static final float FRAME_SECONDS = 0.1f;
    private static final int IDLE = 0, RUN = 1, JUMP = 2, FALL = 3, DEAD = 4, FIRE = 5, EAT = 6,
            BITE = 7, HURT = 8, CROUCH = 9, CRAWL = 10, SIDE = 11, TOP = 12, BOTTOM = 13;
    private static final float FIRE_SECONDS = 0.25f, EAT_SECONDS = 0.5f;
    private final Frames[] animations = new Frames[BOTTOM + 1];
    private final Texture barPixel;
    private final Array<TextureAtlas.AtlasRegion> biteTeeth;
    private final Array<TextureAtlas.AtlasRegion> bitePuff;
    private final CombatShape.Placed biteFlash = new CombatShape.Placed();
    private int currentAnimation = -1;
    private float elapsed;
    private float presentationTime;
    private float actionElapsed;
    private int action = -1;

    public PlayerRenderer(TextureAtlas atlas) {
        String[] names = { "IDLE", "RUN", "JUMP", "FALL", "DEAD", "FIRE", "EAT", "BITE", "HURT", "CROUCH", "CRAWL",
                "SIDE", "TOP", "BOTTOM" };
        for (int i = 0; i < names.length; i++) {
            Array<TextureAtlas.AtlasRegion> regions = atlas.findRegions("NYAM_BIPED_" + names[i]);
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
        biteTeeth = atlas.findRegions("NYAM_BITE_ACTIVE");
        bitePuff = atlas.findRegions("NYAM_BITE_PUFF");
        if (biteTeeth.size == 0 || bitePuff.size == 0) throw new IllegalStateException("Missing air bite frames");
    }

    @Override public void dispose() {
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
        boolean biting = !player.isDefeated() && bite != null && bite.placeBiteGesture(biteFlash);
        if (!player.isDefeated() && !player.canReceiveHit()
                && ((int) (presentationTime / FRAME_SECONDS) & 1) != 0) {
            if (biting) drawBite(batch, actor, bite, biteFlash.bounds, biteFlash.left);
            return;
        }
        PlayerMotor motor = actor.getComponent(PlayerMotor.class);
        int animation = animationFor(actor.getMotion());
        PlayerMotor.ReboundPose rebound = motor.getReboundPose();
        if (rebound != null && !actor.getMotion().grounded && (actor.getMotion().velocity.y >= 0 || !actor.getMotion().affectedByGravity)) {
            animation = switch (rebound.kind()) {
                case SIDE -> SIDE;
                case TOP -> TOP;
                case BOTTOM -> BOTTOM;
            };
        }
        if (motor.isCrouched()) animation = motor.isEnteringLowGap() || animation == RUN ? CRAWL : CROUCH;
        if (!player.canReceiveHit()) animation = HURT;
        if (biting) animation = BITE;
        if (action >= 0) animation = action;
        if (player.isDefeated()) animation = DEAD;
        if (animation != currentAnimation) {
            currentAnimation = animation;
            elapsed = 0;
        }
        Frames selected = animations[animation];
        DirectionType facing = actor.getIntentComponent().getIntent().facing;
        if (animation == SIDE) facing = rebound.supportDirection();
        if (animation == BITE) facing = biteFlash.left ? DirectionType.LEFT : DirectionType.RIGHT;
        Array<TextureRegion> frames = facing == DirectionType.LEFT ? selected.left : selected.right;
        int frameNumber = (int) ((animation == FIRE || animation == EAT ? actionElapsed : elapsed) / FRAME_SECONDS);
        int index = animation == IDLE || animation == RUN || animation == CRAWL
                ? frameNumber % frames.size : Math.min(frames.size - 1, frameNumber);
        if (animation == BITE) {
            float progress = bite.biteActiveProgress();
            index = progress < 1f ? Math.max(0, (int) (progress * 4)) : bite.bitePuffOpacity() > 0.5f ? 4 : 5;
        }
        TextureRegion frame = frames.get(index);
        Transform transform = actor.getTransform();
        float heightScale = motor.isCrouched() ? 0.5f : 1f;
        float recovery = bite == null ? 0 : bite.recoveryProgress();
        float shake = !player.isDefeated() && recovery > 0
                ? ((int) (presentationTime / 0.04f) % 2 == 0 ? 0.035f : -0.035f) : 0;
        float size = frame.getRegionWidth() / (float) WORLD_PIXELS_PER_TILE;
        float drawScaleY = animation == CRAWL || animation == CROUCH ? 1f : heightScale;
        batch.draw(frame, transform.position.x - (size - transform.size.x) / 2 + shake,
                transform.position.y - drawScaleY / WORLD_PIXELS_PER_TILE, size, size * drawScaleY);
        if (biting) drawBite(batch, actor, bite, biteFlash.bounds, biteFlash.left);
        if (!player.isDefeated() && bite != null) {
            Rectangle body = actor.getCollision().bounds;
            float y = transform.position.y + SPRITE_SIZE * heightScale + 0.06f;
            if (recovery > 0) drawTimerBar(batch, body, y, recovery, 1f, 0.6f, 0.18f);
            float active = bite.activeCooldownProgress();
            if (active < 1f) drawTimerBar(batch, body, y + 0.10f, active, 0.35f, 0.75f, 1f);
        }
    }

    private void drawBite(SpriteBatch batch, Actor actor, PlayerBiteController bite, Rectangle bounds, boolean left) {
        float progress = bite.biteActiveProgress();
        Array<TextureAtlas.AtlasRegion> clip = biteTeeth;
        if (progress >= 1f) {
            clip = bitePuff;
            progress = 1f - bite.bitePuffOpacity();
        }
        int index = Math.max(0, Math.min(clip.size - 1, (int) (progress * clip.size)));
        // Frames share a lip anchor and include their own outward travel.
        Transform body = actor.getTransform();
        float direction = left ? -1f : 1f;
        float mouthX = body.position.x + body.size.x / 2f + direction * 5f / WORLD_PIXELS_PER_TILE;
        float mouthY = body.position.y + body.size.y * 0.50f;
        float tipX = left ? bounds.x : bounds.x + bounds.width;
        float height = bounds.height * 1.15f;
        batch.draw(clip.get(index), mouthX, mouthY - height / 2f, tipX - mouthX, height);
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
        if (!motion.grounded) return motion.velocity.y > 0 ? JUMP : FALL;
        return Math.abs(motion.velocity.x) > 0.0625f ? RUN : IDLE;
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
