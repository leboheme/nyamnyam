package com.aramirezochoa.nyamnyam.screen.game.run.actor;

/** Eight normalized firing directions, independent of the player's horizontal facing. */
public enum ShotDirection {
    RIGHT(1, 0), UP_RIGHT(1, 1), UP(0, 1), UP_LEFT(-1, 1),
    LEFT(-1, 0), DOWN_LEFT(-1, -1), DOWN(0, -1), DOWN_RIGHT(1, -1);

    public final float x, y;

    ShotDirection(int x, int y) {
        float scale = x != 0 && y != 0 ? (float) (1 / Math.sqrt(2)) : 1f;
        this.x = x * scale;
        this.y = y * scale;
    }

    public static ShotDirection fromAxes(int x, int y) {
        for (ShotDirection direction : values()) {
            if (Math.signum(direction.x) == x && Math.signum(direction.y) == y) return direction;
        }
        return null;
    }
}
