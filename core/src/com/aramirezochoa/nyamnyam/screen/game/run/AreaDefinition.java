package com.aramirezochoa.nyamnyam.screen.game.run;

/** Area presentation shared by generated runs and standalone debug rooms. */
public enum AreaDefinition {
    THE_LOBBY("the_lobby", "bg_park_forest");

    private final String id;
    private final String backgroundKey;

    AreaDefinition(String id, String backgroundKey) {
        this.id = id;
        this.backgroundKey = backgroundKey;
    }

    public String id() { return id; }

    public static String backgroundFor(String areaName) {
        for (AreaDefinition area : values()) {
            if (area.id.equals(areaName)) return area.backgroundKey;
        }
        return THE_LOBBY.backgroundKey;
    }
}
