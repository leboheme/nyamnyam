package com.aramirezochoa.nyamnyam.screen.game.run.runtime.player;

import com.aramirezochoa.nyamnyam.screen.game.run.actor.DirectionType;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Actor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.ActorComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Motion;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Renderer;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Transform;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.graphics.g2d.TextureRegion;

import com.badlogic.gdx.utils.Array;

import static com.aramirezochoa.nyamnyam.Constant.WORLD_PIXELS_PER_METER;

/** Nyam presentation derived from resolved motion, with no gameplay decisions. */
public final class PlayerRenderer implements Renderer, ActorComponent {
    private static final float FRAME_SECONDS = 0.1f;
    private static final int IDLE = 0, RUN = 1, JUMP = 2, FALL = 3, DEAD = 4, FIRE = 5, EAT = 6,
            HURT = 7, CROUCH = 8, CRAWL = 9, SIDE = 10, TOP = 11, BOTTOM = 12, CEILING_SLIDE = 13;
    private static final float FIRE_SECONDS = 0.25f, EAT_SECONDS = 0.5f;
    private final Frames[] animations = new Frames[CEILING_SLIDE + 1];
    private boolean hasCeilingSlideArt;
    private int currentAnimation = -1;
    private float elapsed;
    private float presentationTime;
    private float actionElapsed;
    private int action = -1;

    public PlayerRenderer(TextureAtlas atlas) {
        String[] names = { "IDLE", "RUN", "JUMP", "FALL", "DEAD", "FIRE", "EAT", "HURT", "CROUCH", "CRAWL",
                "SIDE", "TOP", "BOTTOM", "CEILING_SLIDE" };
        for (int i = 0; i < names.length; i++) {
            Array<TextureAtlas.AtlasRegion> regions = atlas.findRegions("PLAYER_NYAM_" + names[i]);
            if (regions.size == 0 && i == CEILING_SLIDE) {
                animations[i] = animations[CROUCH];
                continue;
            }
            if (i == CEILING_SLIDE) hasCeilingSlideArt = true;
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
        if (!player.isDefeated() && !player.canReceiveHit()
                && ((int) (presentationTime / FRAME_SECONDS) & 1) != 0) return;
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
        if (motor.isCeilingSliding()) animation = CEILING_SLIDE;
        else if (motor.isCrouched()) animation = animation == RUN ? CRAWL : CROUCH;
        if (!player.canReceiveHit()) animation = HURT;
        if (action >= 0) animation = action;
        if (player.isDefeated()) animation = DEAD;
        if (animation != currentAnimation) {
            currentAnimation = animation;
            elapsed = 0;
        }
        Frames selected = animations[animation];
        DirectionType facing = actor.getIntentComponent().getIntent().facing;
        if (animation == SIDE) facing = rebound.supportDirection();
        Array<TextureRegion> frames = facing == DirectionType.LEFT ? selected.left : selected.right;
        float animationFrame = switch (animation) {
            case FIRE -> actionElapsed * frames.size / FIRE_SECONDS;
            case EAT -> actionElapsed * frames.size / EAT_SECONDS;
            default -> elapsed / FRAME_SECONDS;
        };
        int frameNumber = (int) animationFrame;
        int index = animation == IDLE || animation == RUN || animation == CRAWL || animation == CEILING_SLIDE
                ? frameNumber % frames.size : Math.min(frames.size - 1, frameNumber);
        TextureRegion frame = frames.get(index);
        Transform transform = actor.getTransform();
        float width = frame.getRegionWidth() / (float) WORLD_PIXELS_PER_METER;
        float height = frame.getRegionHeight() / (float) WORLD_PIXELS_PER_METER;
        float offsetY = animation == CEILING_SLIDE && hasCeilingSlideArt ? 28f : 2f;
        batch.draw(frame, transform.position.x - (width - transform.size.x) / 2,
                transform.position.y - offsetY / WORLD_PIXELS_PER_METER, width, height);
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
