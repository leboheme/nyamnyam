package com.aramirezochoa.nyamnyam.screen.game.run.enemy;

import com.aramirezochoa.nyamnyam.screen.game.core.entity.avatar.GameWrapperAssistant;
import com.aramirezochoa.nyamnyam.screen.game.core.entity.avatar.types.DirectionType;
import com.badlogic.gdx.math.MathUtils;

import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.*;

/** Forward bursts with short rests; terrain contacts still decide when to turn. */
public class WalkerBehavior extends EnemyBehavior {
    private boolean wallContact, moving = true, regularRest;
    private float phaseTime;

    protected float moveDuration() { return MathUtils.random(WALKER_MOVE_MIN_SECONDS, WALKER_MOVE_MAX_SECONDS); }
    protected float restDuration() { return MathUtils.random(WALKER_REST_MIN_SECONDS, WALKER_REST_MAX_SECONDS); }
    protected float turnPauseDuration() { return WALKER_TURN_PAUSE_SECONDS; }
    protected void onRestFinished() { }
    protected boolean shouldTurnAtEdge(float step) { return false; }

    @Override
    public void init() {
        phaseTime = moveDuration();
    }

    private void turn() {
        avatar.setLookingAt(avatar.getLookingAt().flip());
        moving = false;
        regularRest = false;
        phaseTime = turnPauseDuration();
    }

    @Override
    public boolean update(float deltaTime) {
        wallContact = false;
        if (avatar.grounded && !avatar.isInPortalTransit()) {
            phaseTime -= deltaTime;
            if (phaseTime <= 0) {
                if (moving) {
                    moving = false;
                    regularRest = true;
                    phaseTime = restDuration();
                } else {
                    if (regularRest) onRestFinished();
                    moving = true;
                    regularRest = false;
                    phaseTime = moveDuration();
                }
            }
        }
        float speed = getEnemy().getVelocity();
        float step = (avatar.getLookingAt() == DirectionType.RIGHT ? speed : -speed) * deltaTime;
        if (moving && avatar.grounded && !avatar.isInPortalTransit() && shouldTurnAtEdge(step)) turn();
        avatar.setMovementX(moving ? (avatar.getLookingAt() == DirectionType.RIGHT ? speed : -speed) : 0);
        GameWrapperAssistant.updateEntity(avatar, deltaTime, false);
        if (wallContact) turn();
        return false;
    }

    @Override
    public void onWallContact() { wallContact = true; }

    @Override
    public void reset() {
        wallContact = regularRest = false;
        moving = true;
        phaseTime = 0;
        avatar = null;
    }
}
