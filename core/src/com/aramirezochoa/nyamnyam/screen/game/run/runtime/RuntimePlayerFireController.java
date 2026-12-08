package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.aramirezochoa.nyamnyam.Constant;
import com.aramirezochoa.nyamnyam.media.MediaManager;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.DirectionType;
import com.aramirezochoa.nyamnyam.screen.game.run.BubbleTerrain;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorController;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.PlayerInput;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;

import java.util.function.IntSupplier;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.*;

/** Nyam's own firing cadence and shot placement. */
public final class RuntimePlayerFireController implements ActorController<RuntimeActor> {
    private final PlayerInput input;
    private final RuntimeWorld world;
    private final BubbleTerrain terrain;
    private final TextureAtlas atlas;
    private final MediaManager media;
    private final IntSupplier wear;
    private final Vector2 origin = new Vector2();
    private RuntimeActor player;
    private float cooldown;

    public RuntimePlayerFireController(PlayerInput input, RuntimeWorld world, BubbleTerrain terrain,
                                       TextureAtlas atlas,
                                       MediaManager media, IntSupplier wear) {
        this.input = input;
        this.world = world;
        this.terrain = terrain;
        this.atlas = atlas;
        this.media = media;
        this.wear = wear;
    }

    @Override public void init(RuntimeActor actor) { player = actor; }

    @Override public void update(float deltaTime) {
        cooldown = Math.max(0, cooldown - deltaTime);
        RuntimePlayerComponent state = player.getComponent(RuntimePlayerComponent.class);
        if (cooldown > 0 || state.isDefeated() || (input.shotDirection == null && !input.action)) return;
        fire(player.getIntentComponent().getIntent().facing);
        cooldown = Constant.MAIN_AVATAR_FIRE_TIME_LAPSE;
    }

    private void fire(DirectionType direction) {
        Rectangle body = player.getCollision().bounds;
        boolean right = direction != DirectionType.LEFT;
        float fraction = right ? NYAM_SHOT_FORWARD_FRACTION : 1 - NYAM_SHOT_FORWARD_FRACTION;
        float width = Constant.BEAM_DIMENSION.x;
        float x = body.x + body.width * fraction - width / 2f;
        float y = body.y + (body.height - BEAM_LOGICAL_HEIGHT) / 2f;
        float front = right ? x + width - BEAM_TERRAIN_PROBE_WIDTH : x;
        if (terrain.findFreePosition(front, y, BEAM_TERRAIN_PROBE_WIDTH, BEAM_LOGICAL_HEIGHT,
                0, BEAM_ORIGIN_VERTICAL_ADJUSTMENT, origin)) y = origin.y;

        RuntimeActor beam = RuntimeProjectileFactory.beam(x, y, true, player);
        RuntimeBeamRenderer renderer = new RuntimeBeamRenderer(atlas);
        beam.setRenderer(renderer);
        RuntimeActorBehavior.attach(beam, new RuntimeBeamController(world, terrain,
                atlas, media, right ? 1 : -1, wear.getAsInt(), renderer));
        world.add(beam);
        player.getComponent(RuntimePlayerRenderer.class).showShot();
        media.playSound(MediaManager.SOUND_SHOT);
    }
}
