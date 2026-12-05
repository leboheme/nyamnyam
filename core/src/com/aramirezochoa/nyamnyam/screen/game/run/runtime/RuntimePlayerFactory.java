package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.aramirezochoa.nyamnyam.media.MediaManager;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.PlayerInput;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.NYAM_LOGICAL_HEIGHT;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.NYAM_LOGICAL_WIDTH;

/** Creates the player actor and its components. */
public final class RuntimePlayerFactory {
    private RuntimePlayerFactory() { }

    public static RuntimeActor nyam(float x, float y, PlayerInput input, TextureAtlas atlas, MediaManager media) {
        RuntimeActor actor = new RuntimeActor();
        actor.getTransform().set(x, y, NYAM_LOGICAL_WIDTH, NYAM_LOGICAL_HEIGHT);
        actor.getCollision().layer = CollisionLayer.PLAYER;
        actor.getMotion().affectedByGravity = true;
        actor.addComponent(new RuntimePlayerComponent());
        actor.addComponent(new RuntimeHurtboxes(owner -> owner.getComponent(RuntimePlayerComponent.class)
                .canReceiveHit(), RuntimeHurtboxes.bodyZone(actor)));
        actor.addComponent(new RuntimeIntentComponent());
        RuntimeActorBehavior.attach(actor, new RuntimePlayerController(input));
        actor.addComponent(new RuntimePlayerMotor(media));
        RuntimePlayerRenderer renderer = actor.addComponent(new RuntimePlayerRenderer(atlas));
        actor.setRenderer(renderer);
        actor.syncCollisionBounds();
        return actor;
    }
}
