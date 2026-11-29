package com.aramirezochoa.nyamnyam.screen.game.run.enemy;

import com.aramirezochoa.nyamnyam.screen.game.core.entity.avatar.GameWrapperAssistant;
import com.aramirezochoa.nyamnyam.screen.game.core.TerrainQueries;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.avatar.AvatarLocomotion;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.HOPPER_MAX_WALL_HEIGHT;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.HOPPER_MAX_WALL_WIDTH;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.avatar.types.DirectionType;

/** Tries a jump over a small clear obstacle; success is not predicted. */
public class HopperBehavior extends EnemyBehavior {
    private boolean jumping, wallContact, blockedJump;
    private DirectionType jumpDirection;

    @Override
    public boolean update(float deltaTime) {
        if (avatar.isInPortalTransit()) {
            jumping = blockedJump = false;
            jumpDirection = null;
        }
        if (!jumping && avatar.grounded && !avatar.isInPortalTransit()
                && TerrainQueries.hasWallAhead(avatar.getParent().getCollisionWorld(), avatar.getCollisionBounds(),
                        avatar.getLookingAt(), avatar.dimension.x)) {
            if (TerrainQueries.hasClearanceOverWall(avatar.getParent().getCollisionWorld(), avatar.getCollisionBounds(),
                    avatar.getLookingAt(), avatar.dimension.x, HOPPER_MAX_WALL_HEIGHT,
                    HOPPER_MAX_WALL_WIDTH, avatar.dimension.y * 2)
                    && AvatarLocomotion.jump(avatar)) {
                jumpDirection = avatar.getLookingAt();
                jumping = true;
                blockedJump = false;
            } else {
                avatar.setLookingAt(avatar.getLookingAt().flip());
            }
        }
        if (jumping) avatar.setLookingAt(jumpDirection);
        float speed = getEnemy().getVelocity();
        avatar.setMovementX(avatar.getLookingAt() == DirectionType.RIGHT ? speed : -speed);
        wallContact = false;
        GameWrapperAssistant.updateEntity(avatar, deltaTime, false);
        if (jumping) {
            blockedJump |= wallContact;
            if (avatar.grounded) {
                jumping = false;
                if (blockedJump) avatar.setLookingAt(avatar.getLookingAt().flip());
                blockedJump = false;
            }
        } else if (wallContact) {
            avatar.setLookingAt(avatar.getLookingAt().flip());
        }
        return false;
    }

    @Override
    public void onWallContact() { wallContact = true; }

    @Override
    public void reset() {
        jumping = wallContact = blockedJump = false;
        jumpDirection = null;
        avatar = null;
    }
}
