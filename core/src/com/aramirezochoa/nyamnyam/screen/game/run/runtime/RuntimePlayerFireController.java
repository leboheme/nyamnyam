package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.aramirezochoa.nyamnyam.Constant;
import com.aramirezochoa.nyamnyam.media.MediaManager;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.DirectionType;
import com.aramirezochoa.nyamnyam.screen.game.run.BubbleTerrain;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.*;

/** Places Nyam's charged shot at the front of the resolved player body. */
final class RuntimePlayerFireController {
    private final TextureAtlas atlas;
    private final MediaManager media;
    private final Vector2 origin = new Vector2();

    RuntimePlayerFireController(TextureAtlas atlas, MediaManager media) {
        this.atlas = atlas;
        this.media = media;
    }

    void fire(RuntimeActor player, DirectionType direction, float range, float damage, float speed, boolean fullCharge) {
        RuntimeWorld world = RuntimeExecutionContext.currentWorld();
        BubbleTerrain terrain = new BubbleTerrain(RuntimeExecutionContext.currentTerrain());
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
                atlas, media, right ? 1 : -1, range, damage, speed, fullCharge, renderer));
        world.add(beam);
        player.getComponent(RuntimePlayerRenderer.class).showShot();
        media.playSound(MediaManager.SOUND_SHOT);
    }
}
