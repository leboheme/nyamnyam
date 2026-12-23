package com.aramirezochoa.nyamnyam.screen.game.run.creatures;

import com.aramirezochoa.nyamnyam.screen.game.run.actor.DirectionType;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Actor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.ActorComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Transform;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.Array;

import java.util.EnumMap;

import static com.aramirezochoa.nyamnyam.Constant.WORLD_PIXELS_PER_METER;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.BANQUI_LANDING_PAUSE_SECONDS;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.FOLL_SHOT_WARNING_SECONDS;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.FOLL_SHOT_RECOVERY_SECONDS;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.MOSQUITO_WARNING_SECONDS;

/** Plays the creature's authored poses using its resolved action and direction. */
final class CreatureSpriteRenderer implements ActorComponent, CreaturePresentationRenderer.Sprite {
    private enum Pose { IDLE, WALK, RUSH, RISE, FALL, WARN, FIRE, CHARGE, RECOVER, HURT, DEAD }

    private final EnumMap<Pose, Array<TextureAtlas.AtlasRegion>> frames = new EnumMap<>(Pose.class);
    private final boolean walker;
    private final boolean banqui;
    private final boolean foll;
    private final boolean fly;
    private Pose pose = Pose.IDLE;
    private float elapsed;

    CreatureSpriteRenderer(TextureAtlas atlas, CreatureType type) {
        walker = switch (type) {
            case WALKER, WALKER_B, WALKER_X -> true;
            default -> false;
        };
        banqui = type == CreatureType.BANQUI;
        foll = type == CreatureType.FOLL;
        fly = type == CreatureType.FLY_BLACK || type == CreatureType.FLY_GREEN || type == CreatureType.FLY_RED;
        for (Pose key : Pose.values()) {
            Array<TextureAtlas.AtlasRegion> regions = atlas.findRegions("CREATURE_" + type.name() + "_" + key.name());
            if (regions.size > 0) frames.put(key, regions);
        }
        if (!frames.containsKey(Pose.IDLE)) throw new IllegalStateException("Missing idle pose for " + type);
    }

    @Override public void update(float deltaTime, Actor actor) {
        CreatureAction action = actor.getComponent(CreatureBehaviorComponent.class).currentAction();
        Pose next = switch (action) {
            case DEFEATED, EXPLODE -> Pose.DEAD;
            case HURT -> Pose.HURT;
            case BITE_WARNING, EXPLOSION_WARNING, SHOT_WARNING -> Pose.WARN;
            case FIRE -> Pose.FIRE;
            case RECOVER -> Pose.RECOVER;
            case CHARGE -> Pose.CHARGE;
            case HOP -> actor.getMotion().velocity.y > 0 ? Pose.RISE : Pose.FALL;
            case DROP -> Pose.FALL;
            case CHASE, FOLLOW, PANIC -> Pose.RUSH;
            case THINK, FLY -> Pose.IDLE;
            case PATROL, ADVANCE -> actor.getIntentComponent().getIntent().horizontal == 0 ? Pose.IDLE : Pose.WALK;
        };
        if (next != pose) {
            pose = next;
            elapsed = 0;
        } else elapsed += deltaTime;
    }

    @Override public void render(Actor actor, SpriteBatch batch, float offsetX) {
        Array<TextureAtlas.AtlasRegion> clip = frames.get(pose);
        float frameSeconds = walker ? switch (pose) {
            case WALK -> 0.16f;
            case RUSH, CHARGE -> 0.05f;
            default -> 0.1f;
        } : 0.1f;
        if (fly) frameSeconds = switch (pose) {
            case WARN -> MOSQUITO_WARNING_SECONDS / clip.size;
            case CHARGE -> 0.035f;
            default -> 0.05f;
        };
        if (banqui && pose == Pose.RECOVER) {
            frameSeconds = BANQUI_LANDING_PAUSE_SECONDS / clip.size;
        }
        if (foll && pose == Pose.WARN) {
            frameSeconds = FOLL_SHOT_WARNING_SECONDS / clip.size;
        } else if (foll && pose == Pose.FIRE) {
            frameSeconds = FOLL_SHOT_RECOVERY_SECONDS / clip.size;
        }
        int tick = (int) (elapsed / frameSeconds);
        boolean holdLastFrame = (banqui && (pose == Pose.RISE || pose == Pose.FALL || pose == Pose.RECOVER))
                || (foll && (pose == Pose.WARN || pose == Pose.FIRE));
        TextureRegion frame = clip.get(holdLastFrame ? Math.min(tick, clip.size - 1) : tick % clip.size);
        float width = frame.getRegionWidth() / (float) WORLD_PIXELS_PER_METER;
        float height = frame.getRegionHeight() / (float) WORLD_PIXELS_PER_METER;
        Transform body = actor.getTransform();
        boolean left = actor.getIntentComponent().getIntent().facing == DirectionType.LEFT;
        float x = body.position.x + offsetX + (body.size.x - width) / 2;
        float y = body.position.y - (walker ? 2f / WORLD_PIXELS_PER_METER : 0f);
        if (fly) y += (body.size.y - height) / 2;
        batch.draw(frame, left ? x + width : x, y, left ? -width : width, height);
    }
}
