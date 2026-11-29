package com.aramirezochoa.nyamnyam.screen.game.core.entity.avatar;

/** Physical actions; choosing when to use them belongs to the behavior. */
public final class AvatarLocomotion {
    private AvatarLocomotion() { }

    public static boolean jump(Avatar avatar) {
        if (!avatar.grounded || avatar.isInPortalTransit()) return false;
        avatar.setMovementY(avatar.getJumpVelocity());
        avatar.grounded = false;
        return true;
    }
}
