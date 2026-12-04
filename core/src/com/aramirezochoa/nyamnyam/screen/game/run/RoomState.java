package com.aramirezochoa.nyamnyam.screen.game.run;

import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeActor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeDropComponent;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeMotion;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.RuntimeTransform;
import com.badlogic.gdx.utils.Array;

/** Values saved when an area runtime is disposed during a room transition. */
final class RoomState {
    final Array<Drop> drops = new Array<>();

    static final class Drop {
        final String foodId;
        final int toothId;
        final float x, y, size, vx, vy, rotation, inertiaX, inertiaY;
        final boolean landed;

        Drop(RuntimeActor actor, RuntimeDropComponent drop) {
            RuntimeTransform transform = actor.getTransform();
            RuntimeMotion motion = actor.getMotion();
            foodId = drop.getFoodId();
            toothId = drop.getTooth() == null ? 0 : drop.getTooth().id;
            x = transform.position.x;
            y = transform.position.y;
            size = transform.size.x;
            vx = motion.velocity.x;
            vy = motion.velocity.y;
            rotation = transform.rotation;
            inertiaX = motion.inertia.x;
            inertiaY = motion.inertia.y;
            landed = drop.isLanded();
        }
    }
}
