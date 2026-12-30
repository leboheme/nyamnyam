package com.aramirezochoa.nyamnyam.screen.game.run.runtime.player;

import com.aramirezochoa.nyamnyam.media.MediaManager;
import com.aramirezochoa.nyamnyam.screen.game.run.CharacterStats;
import com.aramirezochoa.nyamnyam.screen.game.run.RunState;
import com.aramirezochoa.nyamnyam.screen.game.run.RunSurvivalService;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Actor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.ActorBehaviorComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.CollisionLayer;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.DamageLayer;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Hurtboxes;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.IntentComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.bubble.BubbleInteraction;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.math.Rectangle;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.NYAM_LOGICAL_HEIGHT;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.NYAM_LOGICAL_WIDTH;

/** Creates the player actor and its components. */
public final class PlayerFactory {
    private PlayerFactory() { }

    public static Actor nyam(float x, float y, TextureAtlas atlas, MediaManager media,
                                    RunState runState, RunSurvivalService survival) {
        CharacterStats stats = runState.getCharacterStats();
        Actor actor = new Actor();
        actor.getTransform().set(x, y, NYAM_LOGICAL_WIDTH, NYAM_LOGICAL_HEIGHT);
        actor.getCollision().layer = CollisionLayer.PLAYER;
        actor.getMotion().affectedByGravity = true;
        actor.addComponent(new PlayerComponent(stats, survival));
        actor.addComponent(DamageLayer.PLAYER);
        actor.addComponent(Hurtboxes.body(owner -> owner.getComponent(PlayerComponent.class).canReceiveHit()));
        actor.addComponent(new IntentComponent());
        actor.addComponent(new BubbleInteraction(new Rectangle(0, 0, 1, 1),
                BubbleInteraction.Response.DIRECTIONAL));
        PlayerShotController shot = actor.addComponent(new PlayerShotController(actor, atlas, media));
        ActorBehaviorComponent.attach(actor, new PlayerController(shot));
        actor.addComponent(new PlayerMotor(media));
        PlayerRenderer renderer = actor.addComponent(new PlayerRenderer(atlas));
        actor.setRenderer(renderer);
        actor.syncCollisionBounds();
        return actor;
    }
}
