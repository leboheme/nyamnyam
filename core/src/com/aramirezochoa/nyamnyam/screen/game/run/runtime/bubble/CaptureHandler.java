package com.aramirezochoa.nyamnyam.screen.game.run.runtime.bubble;

import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Actor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.ActorComponent;

/** Local reactions to suspension and surviving bubble expiry. */
public interface CaptureHandler extends ActorComponent {
    void onCaptured(Actor owner);
    void onReleased(Actor owner);
}
