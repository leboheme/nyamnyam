package com.aramirezochoa.nyamnyam.screen.game.run.runtime.player;

import com.aramirezochoa.nyamnyam.Constant;
import com.aramirezochoa.nyamnyam.media.MediaManager;
import com.aramirezochoa.nyamnyam.screen.game.run.BubbleTerrain;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.DirectionType;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Actor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.ActorBehaviorComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.ActorWorld;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RoomSimulationContext;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.projectile.BeamController;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.projectile.BeamRenderer;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.projectile.ProjectileFactory;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.*;

/** Places Nyam's active shot at the front of the resolved player body. */
final class PlayerFireController {
    private final TextureAtlas atlas;
    private final MediaManager media;
    private final Vector2 origin = new Vector2();

    PlayerFireController(TextureAtlas atlas, MediaManager media) {
        this.atlas = atlas;
        this.media = media;
    }

    void fire(Actor player, DirectionType direction, float range, float damage, float speed) {
        ActorWorld world = RoomSimulationContext.currentWorld();
        BubbleTerrain terrain = new BubbleTerrain(RoomSimulationContext.currentTerrain());
        Rectangle body = player.getCollision().bounds;
        boolean right = direction != DirectionType.LEFT;
        float fraction = right ? NYAM_SHOT_FORWARD_FRACTION : 1 - NYAM_SHOT_FORWARD_FRACTION;
        float width = Constant.BEAM_DIMENSION.x;
        float x = body.x + body.width * fraction - width / 2f;
        float y = body.y + (body.height - BEAM_LOGICAL_HEIGHT) / 2f;
        float front = right ? x + width - BEAM_TERRAIN_PROBE_WIDTH : x;
        if (terrain.findFreePosition(front, y, BEAM_TERRAIN_PROBE_WIDTH, BEAM_LOGICAL_HEIGHT,
                0, BEAM_ORIGIN_VERTICAL_ADJUSTMENT, origin)) y = origin.y;

        Actor beam = ProjectileFactory.beam(x, y, true, player);
        BeamRenderer renderer = new BeamRenderer(atlas, right);
        beam.setRenderer(renderer);
        ActorBehaviorComponent.attach(beam, new BeamController(world, terrain,
                atlas, media, right ? 1 : -1, range, damage, speed, renderer));
        world.add(beam);
        player.getComponent(PlayerRenderer.class).showShot();
        media.playSound(MediaManager.SOUND_SHOT);
    }
}
