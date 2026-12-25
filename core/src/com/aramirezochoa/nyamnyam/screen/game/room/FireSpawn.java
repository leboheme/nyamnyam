package com.aramirezochoa.nyamnyam.screen.game.room;

/** Fire identity, bottom-left grid coordinates and authored state. */
public record FireSpawn(int id, int x, int y, State initialState) {
    public enum State { LIT, EXTINGUISHED }
}
