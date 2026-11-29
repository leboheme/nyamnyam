package com.aramirezochoa.nyamnyam.screen.game.run.enemy;

import com.aramirezochoa.nyamnyam.screen.game.core.entity.avatar.GameWrapperAssistant;
import com.aramirezochoa.nyamnyam.screen.game.core.TerrainQueries;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.avatar.AvatarLocomotion;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.avatar.types.DirectionType;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.*;

/** Local obstacle jumps with a short preparation and landing recovery. */
public class HopperBehavior extends EnemyBehavior {
    private enum Phase { WALK, PREPARE, JUMP, RECOVER }
    private Phase phase = Phase.WALK;
    private boolean wallContact, blockedJump;
    private float phaseTime;
    private DirectionType jumpDirection;

    protected void updateIntent(float deltaTime) { }
    protected boolean wantsToMove() { return true; }
    protected float prepareDuration() { return HOPPER_JUMP_PREPARE_SECONDS; }
    protected float recoverDuration() { return HOPPER_LANDING_RECOVER_SECONDS; }

    protected void handleWall() {
        avatar.setLookingAt(avatar.getLookingAt().flip());
    }

    private boolean wallAhead() {
        return TerrainQueries.hasWallAhead(avatar.getParent().getCollisionWorld(), avatar.getCollisionBounds(),
                avatar.getLookingAt(), avatar.dimension.x);
    }

    private boolean clearJump() {
        return TerrainQueries.hasClearanceOverWall(avatar.getParent().getCollisionWorld(), avatar.getCollisionBounds(),
                avatar.getLookingAt(), avatar.dimension.x, HOPPER_MAX_WALL_HEIGHT,
                HOPPER_MAX_WALL_WIDTH, avatar.dimension.y * 2);
    }

    private void launchJump() {
        if (AvatarLocomotion.jump(avatar)) {
            jumpDirection = avatar.getLookingAt();
            phase = Phase.JUMP;
            blockedJump = false;
        } else phase = Phase.WALK;
    }

    @Override
    public boolean update(float deltaTime) {
        if (avatar.isInPortalTransit()) {
            phase = Phase.WALK;
            blockedJump = false;
            phaseTime = 0;
            jumpDirection = null;
        }
        updateIntent(deltaTime);
        if (phase == Phase.RECOVER) {
            phaseTime -= deltaTime;
            if (phaseTime <= 0) phase = Phase.WALK;
        }
        if (phase == Phase.PREPARE) {
            if (!avatar.grounded || !wantsToMove()) phase = Phase.WALK;
            else {
                avatar.setLookingAt(jumpDirection);
                phaseTime -= deltaTime;
                if (phaseTime <= 0) {
                    if (!wallAhead()) phase = Phase.WALK;
                    else if (clearJump()) launchJump();
                    else {
                        phase = Phase.WALK;
                        handleWall();
                    }
                }
            }
        } else if (phase == Phase.WALK && wantsToMove() && avatar.grounded
                && !avatar.isInPortalTransit() && wallAhead()) {
            if (clearJump()) {
                jumpDirection = avatar.getLookingAt();
                phaseTime = prepareDuration();
                if (phaseTime > 0) phase = Phase.PREPARE;
                else launchJump();
            } else handleWall();
        }
        if (phase == Phase.JUMP) avatar.setLookingAt(jumpDirection);
        float speed = getEnemy().getVelocity();
        avatar.setMovementX(phase == Phase.JUMP || phase == Phase.WALK && wantsToMove()
                ? (avatar.getLookingAt() == DirectionType.RIGHT ? speed : -speed) : 0);
        wallContact = false;
        GameWrapperAssistant.updateEntity(avatar, deltaTime, false);
        if (phase == Phase.JUMP) {
            blockedJump |= wallContact;
            if (avatar.grounded) {
                if (blockedJump) handleWall();
                phaseTime = recoverDuration();
                phase = phaseTime > 0 ? Phase.RECOVER : Phase.WALK;
                blockedJump = false;
            }
        } else if (wallContact) {
            phase = Phase.WALK;
            handleWall();
        }
        return false;
    }

    @Override public void onWallContact() { wallContact = true; }

    @Override
    public void reset() {
        phase = Phase.WALK;
        phaseTime = 0;
        wallContact = blockedJump = false;
        jumpDirection = null;
        avatar = null;
    }
}
