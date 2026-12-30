package com.aramirezochoa.nyamnyam.screen.game.run.runtime.player;

import com.aramirezochoa.nyamnyam.Constant;
import com.aramirezochoa.nyamnyam.media.MediaManager;
import com.aramirezochoa.nyamnyam.screen.game.room.CollisionWorld;
import com.aramirezochoa.nyamnyam.screen.game.room.TerrainCollisionProfile;
import com.aramirezochoa.nyamnyam.screen.game.room.TerrainQueries;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.ShotDirection;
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

    void fire(Actor player, ShotDirection direction, float range, float damage, float speed, float size) {
        ActorWorld world = RoomSimulationContext.currentWorld();
        CollisionWorld terrain = RoomSimulationContext.currentTerrain();
        Rectangle body = player.getCollision().bounds;
        float width = Constant.BEAM_DIMENSION.x * size;
        float height = Constant.BEAM_DIMENSION.y * size;
        float x = body.x + (body.width - width) / 2f;
        float y = body.y + (body.height - height) / 2f;
        CollisionWorld flight = TerrainCollisionProfile.SOLID_ONLY.view(terrain);
        float rise = 5f / Constant.WORLD_PIXELS_PER_METER;
        if (TerrainQueries.canTravel(flight, x, y, width, height, 0, rise)) y += rise;
        float mouthOffset = body.width * (NYAM_SHOT_FORWARD_FRACTION - 0.5f);
        float dx = direction.x * mouthOffset, dy = direction.y * mouthOffset;
        // If the mouth is against a wall, let the first flight step resolve the hit.
        if (TerrainQueries.canTravel(flight, x, y, width, height, dx, dy)) {
            x += dx;
            y += dy;
        }

        Actor beam = ProjectileFactory.beam(x, y, width, height, player, damage, atlas);
        BeamRenderer renderer = new BeamRenderer(atlas, direction);
        beam.setRenderer(renderer);
        ActorBehaviorComponent.attach(beam, new BeamController(world, terrain,
                atlas, media, direction, range, speed, renderer));
        world.add(beam);
        player.getComponent(PlayerRenderer.class).showShot();
        media.playSound(MediaManager.SOUND_SHOT);
    }
}
