package com.aramirezochoa.nyamnyam.screen.game.run.creature;

import com.badlogic.gdx.math.MathUtils;

/** Reusable movement/rest rhythm. The owner chooses direction and reacts to threats. */
final class WanderCycle {
    private boolean moving;
    private float remaining;

    void start(float minMove, float maxMove) {
        moving = true;
        remaining = MathUtils.random(minMove, maxMove);
    }

    void pause(float seconds) {
        moving = false;
        remaining = seconds;
    }

    void update(float deltaTime, float minMove, float maxMove, float minRest, float maxRest) {
        remaining -= deltaTime;
        if (remaining > 0) return;
        if (moving) {
            moving = false;
            remaining = MathUtils.random(minRest, maxRest);
        } else start(minMove, maxMove);
    }

    boolean isMoving() { return moving; }
}
