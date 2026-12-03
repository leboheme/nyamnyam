package com.aramirezochoa.nyamnyam.screen.game.run.runtime;

import com.aramirezochoa.nyamnyam.screen.game.core.CollisionLayer;
import com.aramirezochoa.nyamnyam.screen.game.run.actor.PlayerInput;
import com.aramirezochoa.nyamnyam.screen.game.room.RoomInstance;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.NYAM_LOGICAL_HEIGHT;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.NYAM_LOGICAL_WIDTH;

/** Builds the JSON player without creating a MainAvatar. */
public final class RuntimePlayerFactory {
    private RuntimePlayerFactory() { }

    public static RuntimeActor nyam(float x, float y, PlayerInput input, RoomInstance room,
                                    TextureAtlas atlas) {
        RuntimeActor actor = new RuntimeActor();
        actor.getTransform().set(x, y, NYAM_LOGICAL_WIDTH, NYAM_LOGICAL_HEIGHT);
        actor.getCollision().layer = CollisionLayer.PLAYER;
        actor.getMotion().affectedByGravity = true;
        actor.addComponent(new RuntimePlayerComponent());
        actor.addComponent(new RuntimeIntentComponent());
        actor.addComponent(new RuntimeActorBehavior(new RuntimePlayerController(input)));
        actor.addComponent(new RuntimePlayerMotor(room));
        RuntimePlayerRenderer renderer = actor.addComponent(new RuntimePlayerRenderer(atlas));
        actor.setRenderer(renderer);
        actor.syncCollisionBounds();
        return actor;
    }
}
