package com.aramirezochoa.nyamnyam.screen.game.run.ai;

import com.aramirezochoa.nyamnyam.screen.game.run.actor.DirectionType;

/** Direction of a creature's instinctive query, independent of its facing. */
public enum SenseDirection {
    LEFT, RIGHT, UP, DOWN;

    public static SenseDirection horizontal(DirectionType facing) {
        return facing == DirectionType.RIGHT ? RIGHT : LEFT;
    }
}
