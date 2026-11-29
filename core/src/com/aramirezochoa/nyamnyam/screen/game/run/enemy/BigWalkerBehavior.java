package com.aramirezochoa.nyamnyam.screen.game.run.enemy;

import com.badlogic.gdx.math.MathUtils;
import static com.aramirezochoa.nyamnyam.screen.game.run.PrototypeBalance.*;

/** Long, steady marches, longer rests and a deliberate pause after turning. */
public class BigWalkerBehavior extends WalkerBehavior {
    @Override protected float moveDuration() { return MathUtils.random(BIG_WALKER_MOVE_MIN_SECONDS, BIG_WALKER_MOVE_MAX_SECONDS); }
    @Override protected float restDuration() { return MathUtils.random(BIG_WALKER_REST_MIN_SECONDS, BIG_WALKER_REST_MAX_SECONDS); }
    @Override protected float turnPauseDuration() { return BIG_WALKER_TURN_PAUSE_SECONDS; }
}
