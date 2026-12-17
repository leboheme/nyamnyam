package com.aramirezochoa.nyamnyam.screen.game.run;

/** Shared environment assets, independent of room-authored props tilesets. */
public enum EnvironmentTheme {
    PARK("park");

    private final String id;

    EnvironmentTheme(String id) { this.id = id; }

    public String getAtlasPath() { return "data/game/environments/" + id + "/environment.atlas"; }
    public String getPerimeterPath() { return "data/game/environments/" + id + "/environment-perimeter.json"; }
}
