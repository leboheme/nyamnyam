package com.aramirezochoa.nyamnyam.screen.game.run.enemy;

import com.aramirezochoa.nyamnyam.screen.game.core.entity.avatar.main.MainAvatar;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.avatar.types.DirectionType;
import com.aramirezochoa.nyamnyam.screen.game.core.perception.VisionField;
import com.aramirezochoa.nyamnyam.screen.game.core.perception.VisionQueries;
import com.badlogic.gdx.math.Rectangle;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.*;

/** Patrols, then pursues a last observed position using local Hopper locomotion. */
public class ChaserBehavior extends HopperBehavior {
    public static final VisionField VISION = new VisionField(CHASER_VISION_RANGE,
            CHASER_VISION_HALF_ANGLE_DEGREES, CHASER_VISIBLE_SAMPLES);
    private float senseTimer, memoryLeft, lastSeenX, lastSeenY;
    private boolean moving = true;

    @Override
    public void init() {
        // Stable offsets spread initial sensing work over the first interval.
        senseTimer = (getEnemy().getId() % 10) * CHASER_SENSE_INTERVAL_SECONDS / 10;
    }

    @Override
    protected void updateIntent(float deltaTime) {
        if (avatar.isInPortalTransit()) return;
        memoryLeft = Math.max(0, memoryLeft - deltaTime);
        senseTimer -= deltaTime;
        if (senseTimer <= 0) {
            senseTimer = CHASER_SENSE_INTERVAL_SECONDS;
            MainAvatar target = avatar.getParent().getEntityWorld().getMainAvatar();
            if (target != null && target.isCollisionActive()) {
                Rectangle eye = avatar.getCollisionBounds();
                if (VisionQueries.canSee(avatar.getParent().getCollisionWorld(), eye.x + eye.width / 2,
                        eye.y + eye.height * 0.75f, avatar.getLookingAt(), VISION, target.getCollisionBounds())) {
                    lastSeenX = target.getCollisionBounds().x + target.getCollisionBounds().width / 2;
                    lastSeenY = target.getCollisionBounds().y + target.getCollisionBounds().height / 2;
                    memoryLeft = CHASER_MEMORY_SECONDS;
                }
            }
        }
        moving = true;
        if (memoryLeft > 0) {
            Rectangle body = avatar.getCollisionBounds();
            float dx = lastSeenX - (body.x + body.width / 2);
            if (Math.abs(dx) <= CHASER_TARGET_HORIZONTAL_TOLERANCE) moving = false;
            else avatar.setLookingAt(dx > 0 ? DirectionType.RIGHT : DirectionType.LEFT);
        }
    }

    public boolean hasRememberedTarget() { return memoryLeft > 0; }
    public float getLastSeenX() { return lastSeenX; }
    public float getLastSeenY() { return lastSeenY; }

    @Override
    protected boolean wantsToMove() { return moving; }

    @Override
    protected void handleWall() {
        if (memoryLeft > 0) moving = false;
        else super.handleWall();
    }

    @Override
    public void reset() {
        super.reset();
        senseTimer = memoryLeft = lastSeenX = lastSeenY = 0;
        moving = true;
    }
}
