package com.aramirezochoa.nyamnyam.screen.game.run.enemy;

import com.aramirezochoa.nyamnyam.screen.game.core.entity.avatar.main.MainAvatar;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.Entity;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.avatar.types.DirectionType;
import com.aramirezochoa.nyamnyam.screen.game.core.perception.VisionField;
import com.aramirezochoa.nyamnyam.screen.game.core.perception.VisionQueries;
import com.aramirezochoa.nyamnyam.screen.game.core.perception.VisionTrait;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.utils.Array;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.*;

/** Patrols, then pursues a last observed position using local Hopper locomotion. */
public class ChaserBehavior extends HopperBehavior implements VisionTrait {
    public static final VisionField VISION = new VisionField(CHASER_VISION_RANGE,
            CHASER_VISION_HALF_ANGLE_DEGREES, CHASER_VISIBLE_SAMPLES);
    private enum Mode { PATROL, CHASE, SEARCH }

    private Mode mode = Mode.PATROL;
    private float senseTimer, memoryLeft, lastSeenX, lastSeenY, lookTimer;
    private int looksLeft;
    private boolean targetVisible;
    private boolean moving = true;
    private final Array<Entity> visible = new Array<Entity>(8);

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
        if (mode == Mode.SEARCH) {
            lookTimer -= deltaTime;
            if (lookTimer <= 0) {
                if (--looksLeft == 0) mode = Mode.PATROL;
                else turnToSearch();
            }
        }
        if (senseTimer <= 0) {
            senseTimer = CHASER_SENSE_INTERVAL_SECONDS;
            targetVisible = false;
            Rectangle eye = avatar.getCollisionBounds();
            VisionQueries.observe(avatar.getParent().getCollisionWorld(), avatar.getParent().getEntityWorld(),
                    avatar, eye.x + eye.width / 2, eye.y + eye.height * 0.75f,
                    getVisionDirection(avatar), VISION, visible);
            MainAvatar target = avatar.getParent().getEntityWorld().getMainAvatar();
            if (target != null && visible.contains(target, true)) {
                lastSeenX = target.getCollisionBounds().x + target.getCollisionBounds().width / 2;
                lastSeenY = target.getCollisionBounds().y + target.getCollisionBounds().height / 2;
                memoryLeft = CHASER_MEMORY_SECONDS;
                targetVisible = true;
                mode = Mode.CHASE;
                looksLeft = 0;
            }
        }
        moving = mode != Mode.SEARCH;
        if (mode == Mode.CHASE) {
            Rectangle body = avatar.getCollisionBounds();
            float dx = lastSeenX - (body.x + body.width / 2);
            boolean reached = Math.abs(dx) <= CHASER_TARGET_HORIZONTAL_TOLERANCE;
            if (avatar.grounded && (memoryLeft <= 0 || reached && !targetVisible)) {
                mode = Mode.SEARCH;
                looksLeft = 2;
                turnToSearch();
                moving = false;
            } else if (reached) {
                moving = false;
            } else {
                avatar.setLookingAt(dx > 0 ? DirectionType.RIGHT : DirectionType.LEFT);
            }
        }
    }

    private void turnToSearch() {
        avatar.setLookingAt(avatar.getLookingAt().flip());
        lookTimer = MathUtils.random(CHASER_SEARCH_LOOK_MIN_SECONDS, CHASER_SEARCH_LOOK_MAX_SECONDS);
        senseTimer = 0; // Evaluate the new side at the next observation opportunity.
    }

    public boolean hasRememberedTarget() { return mode != Mode.PATROL; }
    public float getLastSeenX() { return lastSeenX; }
    public float getLastSeenY() { return lastSeenY; }
    @Override public VisionField getVisionField() { return VISION; }
    @Override public float getVisionEyeHeightFraction() { return 0.75f; }

    // The pursuer keeps its immediate jump response; Hopper owns the deliberate rhythm.
    @Override protected float prepareDuration() { return 0; }
    @Override protected float recoverDuration() { return 0; }

    @Override
    protected boolean wantsToMove() { return moving; }

    @Override
    protected void handleWall() {
        if (mode != Mode.PATROL) moving = false;
        else super.handleWall();
    }

    @Override
    public void reset() {
        super.reset();
        senseTimer = memoryLeft = lastSeenX = lastSeenY = lookTimer = 0;
        looksLeft = 0;
        mode = Mode.PATROL;
        targetVisible = false;
        moving = true;
        visible.clear();
    }
}
