package com.aramirezochoa.nyamnyam.screen.game.room;

/** Electric panel identity, bottom-left grid coordinates and pulse pattern. */
public record ElectricPanelSpawn(int id, int x, int y, Pattern pattern) {
    public enum Pattern { ALTERNATING, TWO_SAFE, DOUBLE_DISCHARGE }
}
