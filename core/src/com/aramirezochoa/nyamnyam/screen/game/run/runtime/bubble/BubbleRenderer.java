package com.aramirezochoa.nyamnyam.screen.game.run.runtime.bubble;

import com.aramirezochoa.nyamnyam.Constant;
import com.aramirezochoa.nyamnyam.screen.game.run.creatures.CreatureType;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Actor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Renderer;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Transform;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.Array;

import java.util.EnumMap;

import static com.aramirezochoa.nyamnyam.Constant.WORLD_PIXELS_PER_METER;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.BUBBLE_BASE_LIFETIME_SECONDS;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.BUBBLE_COLD_SECONDS;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.BUBBLE_WARM_SECONDS;

/** Composes the curled captive beneath the bubble's translucent rim and highlights. */
public final class BubbleRenderer implements Renderer {
    private enum Phase { COLD, WARM, HOT, PRESSED, BURST, EXPIRE }

    private static final float FRAME_SECONDS = 0.1f;
    private static final float TRAPPED_FRAME_SECONDS = 0.2f;
    private static final float EXPIRATION_SECONDS = 0.3f;
    private static final float GROWTH_SECONDS = 0.2f;
    private static final float INITIAL_SCALE = 0.2f;
    private static final float CAPTIVE_INNER_FRACTION = 0.76f;
    private final EnumMap<Phase, Array<TextureAtlas.AtlasRegion>> animations = new EnumMap<>(Phase.class);
    private final EnumMap<CreatureType, Array<TextureAtlas.AtlasRegion>> captives = new EnumMap<>(CreatureType.class);

    public BubbleRenderer(TextureAtlas atlas) {
        for (Phase phase : Phase.values()) animations.put(phase, regions(atlas, "BUBBLE_" + phase.name()));
        for (CreatureType type : CreatureType.values()) {
            captives.put(type, regions(atlas, "CREATURE_" + type.name() + "_TRAPPED"));
        }
    }

    @Override public void render(Actor actor, SpriteBatch batch) {
        BubbleComponent bubble = actor.getComponent(BubbleComponent.class);
        Phase phase = phase(bubble, actor.getComponent(BubbleMotor.class));
        float elapsed = bubble.getElapsedLifetime();
        Array<TextureAtlas.AtlasRegion> frames = animations.get(phase);
        int index = switch (phase) {
            case BURST -> Math.min(frames.size - 1,
                    (int) (bubble.getBurstElapsed() / Constant.EXPLODE_TIME * frames.size));
            case EXPIRE -> Math.min(frames.size - 1,
                    (int) ((elapsed - (BUBBLE_BASE_LIFETIME_SECONDS - EXPIRATION_SECONDS))
                            / EXPIRATION_SECONDS * frames.size));
            default -> (int) (elapsed / FRAME_SECONDS) % frames.size;
        };
        Transform body = actor.getTransform();
        float centerX = body.position.x + body.size.x / 2;
        float centerY = body.position.y + body.size.y / 2;
        float growth = INITIAL_SCALE + (1f - INITIAL_SCALE) * Math.min(1f, elapsed / GROWTH_SECONDS);
        BubbleCapture capture = actor.getComponent(BubbleCapture.class);
        if (capture != null && phase != Phase.BURST) {
            Array<TextureAtlas.AtlasRegion> poses = captives.get(capture.getCreatureType());
            TextureRegion captive = poses.get((int) (elapsed / TRAPPED_FRAME_SECONDS) % poses.size);
            float scale = Math.min(1f / WORLD_PIXELS_PER_METER,
                    Math.min(body.size.x, body.size.y) * CAPTIVE_INNER_FRACTION
                            / Math.max(captive.getRegionWidth(), captive.getRegionHeight()));
            float width = captive.getRegionWidth() * scale * growth;
            float height = captive.getRegionHeight() * scale * growth;
            batch.draw(captive, centerX - width / 2, centerY - height / 2, width, height);
        }

        TextureRegion rim = frames.get(index);
        // The 96 px canvas includes particle margins around a 64 px resting circle.
        float width = rim.getRegionWidth() / (float) WORLD_PIXELS_PER_METER * body.size.x * growth;
        float height = rim.getRegionHeight() / (float) WORLD_PIXELS_PER_METER * body.size.y * growth;
        boolean pushedLeft = phase == Phase.PRESSED && actor.getMotion().velocity.x < 0;
        batch.draw(rim, pushedLeft ? centerX + width / 2 : centerX - width / 2,
                centerY - height / 2, pushedLeft ? -width : width, height);
    }

    private Phase phase(BubbleComponent bubble, BubbleMotor motor) {
        if (bubble.isBursting()) return Phase.BURST;
        float elapsed = bubble.getElapsedLifetime();
        if (elapsed >= BUBBLE_BASE_LIFETIME_SECONDS - EXPIRATION_SECONDS) return Phase.EXPIRE;
        if (motor.isBeingPushed()) return Phase.PRESSED;
        if (elapsed >= BUBBLE_COLD_SECONDS + BUBBLE_WARM_SECONDS) return Phase.HOT;
        return elapsed >= BUBBLE_COLD_SECONDS ? Phase.WARM : Phase.COLD;
    }

    private Array<TextureAtlas.AtlasRegion> regions(TextureAtlas atlas, String name) {
        Array<TextureAtlas.AtlasRegion> result = atlas.findRegions(name);
        if (result.size == 0) throw new IllegalStateException("Missing bubble presentation " + name);
        return result;
    }
}
