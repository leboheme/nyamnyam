package com.aramirezochoa.nyamnyam.screen.game.run;

import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Actor;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Motion;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.Transform;
import com.aramirezochoa.nyamnyam.screen.game.run.runtime.drop.DropComponent;
import com.badlogic.gdx.utils.Array;

/** Values saved when an area runtime is disposed during a room transition. */
final class RoomState {
    final Array<Drop> drops = new Array<>();

    static final class Drop {
        final String foodId;
        final int pickupId;
        final float x, y, size, vx, vy, rotation, inertiaX, inertiaY;
        final boolean landed;

        Drop(Actor actor, DropComponent drop) {
            Transform transform = actor.getTransform();
            Motion motion = actor.getMotion();
            foodId = drop.getFoodId();
            pickupId = drop.getPickup() == null ? 0 : drop.getPickup().id;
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
