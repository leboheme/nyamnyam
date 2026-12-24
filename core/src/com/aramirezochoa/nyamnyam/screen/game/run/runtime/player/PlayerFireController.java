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

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.*;

/** Places Nyam's active shot at the front of the resolved player body. */
final class PlayerFireController {
    private final TextureAtlas atlas;
    private final MediaManager media;

    PlayerFireController(TextureAtlas atlas, MediaManager media) {
        this.atlas = atlas;
        this.media = media;
    }

    void fire(Actor player, DirectionType direction, float range, float damage, float speed) {
        ActorWorld world = RoomSimulationContext.currentWorld();
        BubbleTerrain terrain = new BubbleTerrain(RoomSimulationContext.currentTerrain());
        Rectangle body = player.getCollision().bounds;
        boolean right = direction != DirectionType.LEFT;
        float width = Constant.BEAM_DIMENSION.x;
        float height = Constant.BEAM_DIMENSION.y;
        float x = body.x + (body.width - width) / 2f;
        float y = body.y + (body.height - height) / 2f;
        float mouthOffset = body.width * (NYAM_SHOT_FORWARD_FRACTION - 0.5f);
        float dx = right ? mouthOffset : -mouthOffset;
        // If the mouth is against a wall, let the first flight step resolve the hit.
        if (terrain.canTravel(x, y, width, height, dx, 0)) x += dx;

        Actor beam = ProjectileFactory.beam(x, y, player, damage, atlas);
        BeamRenderer renderer = new BeamRenderer(atlas, right);
        beam.setRenderer(renderer);
        ActorBehaviorComponent.attach(beam, new BeamController(world, terrain,
                atlas, media, right ? 1 : -1, range, speed, renderer));
        world.add(beam);
        player.getComponent(PlayerRenderer.class).showShot();
        media.playSound(MediaManager.SOUND_SHOT);
    }
}
