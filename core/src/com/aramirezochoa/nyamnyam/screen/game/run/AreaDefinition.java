package com.aramirezochoa.nyamnyam.screen.game.run;

/** Provisional code-side area presentation; unknown areas use the park. */
public enum AreaDefinition {
    THE_LOBBY("the_lobby", EnvironmentTheme.PARK);

    private final String id;
    private final EnvironmentTheme environment;

    AreaDefinition(String id, EnvironmentTheme environment) {
        this.id = id;
        this.environment = environment;
    }

    public static EnvironmentTheme environmentFor(String areaName) {
        for (AreaDefinition area : values()) {
            if (area.id.equals(areaName)) return area.environment;
        }
        return EnvironmentTheme.PARK;
    }
}
