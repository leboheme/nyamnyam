package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.aramirezochoa.nyamnyam.Constant;
import com.aramirezochoa.nyamnyam.media.MediaManager;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.avatar.types.DirectionType;
import com.aramirezochoa.nyamnyam.screen.game.run.BubbleTerrain;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.ActorController;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.*;

/** Nyam's own firing cadence and shot placement. */
public final class RuntimePlayerFireController implements ActorController<RuntimeActor> {
    private RuntimeWorld world;
    private BubbleTerrain terrain;
    private RuntimePortalSystem portals;
    private TextureAtlas atlas;
    private MediaManager media;
    private final Vector2 origin = new Vector2();
    private RuntimeActor player;
    private float cooldown;

    public RuntimePlayerFireController(RuntimeWorld world, BubbleTerrain terrain,
                                       RuntimePortalSystem portals, TextureAtlas atlas,
                                       MediaManager media) {
        enterArea(world, terrain, portals, atlas, media);
    }

    public void enterArea(RuntimeWorld world, BubbleTerrain terrain,
                          RuntimePortalSystem portals, TextureAtlas atlas, MediaManager media) {
        this.world = world;
        this.terrain = terrain;
        this.portals = portals;
        this.atlas = atlas;
        this.media = media;
    }

    @Override public void init(RuntimeActor actor) { player = actor; }

    @Override public void update(float deltaTime) {
        cooldown = Math.max(0, cooldown - deltaTime);
        RuntimePlayerComponent state = player.getComponent(RuntimePlayerComponent.class);
        if (cooldown > 0 || state.isDefeated() || !player.getIntentComponent().getIntent().action) return;
        fire();
        cooldown = Constant.MAIN_AVATAR_FIRE_TIME_LAPSE;
    }

    private void fire() {
        Rectangle body = player.getCollision().bounds;
        boolean right = player.getIntentComponent().getIntent().facing != DirectionType.LEFT;
        float fraction = right ? NYAM_SHOT_FORWARD_FRACTION : 1 - NYAM_SHOT_FORWARD_FRACTION;
        float width = Constant.BEAM_DIMENSION.x;
        float x = body.x + body.width * fraction - width / 2f;
        float y = body.y + (body.height - BEAM_LOGICAL_HEIGHT) / 2f;
        float front = right ? x + width - 1 : x;
        if (terrain.findFreePosition(front, y, 1, BEAM_LOGICAL_HEIGHT,
                0, BEAM_ORIGIN_VERTICAL_ADJUSTMENT, origin)) y = origin.y;

        RuntimeActor beam = RuntimeProjectileFactory.beam(x, y, true, player);
        RuntimeBeamRenderer renderer = new RuntimeBeamRenderer(atlas);
        beam.setRenderer(renderer);
        RuntimeActorBehavior.attach(beam, new RuntimeBeamController(world, terrain,
                portals, atlas, media, right ? 1 : -1, renderer));
        world.add(beam);
        player.getComponent(RuntimePlayerRenderer.class).showShot();
        media.playSound(MediaManager.SOUND_SHOT);
    }
}
