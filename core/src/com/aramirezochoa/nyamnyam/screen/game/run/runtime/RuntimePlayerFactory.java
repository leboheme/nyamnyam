package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.aramirezochoa.nyamnyam.media.MediaManager;
import com.aramirezochoa.nyamnyam.screen.game.run.CharacterStats;
import com.aramirezochoa.nyamnyam.screen.game.run.RunState;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.math.Rectangle;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.NYAM_LOGICAL_HEIGHT;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.NYAM_LOGICAL_WIDTH;

/** Creates the player actor and its components. */
public final class RuntimePlayerFactory {
    private RuntimePlayerFactory() { }

    public static RuntimeActor nyam(float x, float y, TextureAtlas atlas, MediaManager media,
                                    RunState runState) {
        CharacterStats stats = runState.getCharacterStats();
        RuntimeActor actor = new RuntimeActor();
        actor.getTransform().set(x, y, NYAM_LOGICAL_WIDTH, NYAM_LOGICAL_HEIGHT);
        actor.getCollision().layer = CollisionLayer.PLAYER;
        actor.getMotion().affectedByGravity = true;
        actor.addComponent(new RuntimePlayerComponent(stats));
        actor.addComponent(RuntimeHurtboxes.body(owner -> owner.getComponent(RuntimePlayerComponent.class).canReceiveHit()));
        actor.addComponent(new RuntimeIntentComponent());
        actor.addComponent(new RuntimeBubbleInteraction(new Rectangle(0, 0, 1, 1),
                RuntimeBubbleInteraction.Response.DIRECTIONAL));
        RuntimePlayerBiteController bite = actor.addComponent(new RuntimePlayerBiteController(actor, atlas, media, stats, runState.getActiveCooldown()));
        RuntimeActorBehavior.attach(actor, new RuntimePlayerController(bite));
        actor.addComponent(new RuntimePlayerMotor(media, stats));
        RuntimePlayerRenderer renderer = actor.addComponent(new RuntimePlayerRenderer(atlas));
        actor.setRenderer(renderer);
        actor.syncCollisionBounds();
        return actor;
    }
}
