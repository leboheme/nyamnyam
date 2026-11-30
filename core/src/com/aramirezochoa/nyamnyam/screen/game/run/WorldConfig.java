package com.aramirezochoa.nyamnyam.screen.game.run;

import com.aramirezochoa.nyamnyam.screen.game.room.RoomAppearance;

/** Authored composition catalog and visual theme, loaded directly by LibGDX Json. */
public class WorldConfig {
    public String[] compositions;
    /** Compatibility data for the retired multi-module generator, not consumed by area. */
    public String[] rooms;
    public RoomAppearance theme;

    public WorldConfig() {
    }
}
