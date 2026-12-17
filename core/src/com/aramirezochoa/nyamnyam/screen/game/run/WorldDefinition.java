package com.aramirezochoa.nyamnyam.screen.game.run;

/** Provisional code-side world presentation; unknown worlds use the park. */
public enum WorldDefinition {
    WORLD_01("world_01", EnvironmentTheme.PARK);

    private final String id;
    private final EnvironmentTheme environment;

    WorldDefinition(String id, EnvironmentTheme environment) {
        this.id = id;
        this.environment = environment;
    }

    public static EnvironmentTheme environmentFor(String worldName) {
        for (WorldDefinition world : values()) {
            if (world.id.equals(worldName)) return world.environment;
        }
        return EnvironmentTheme.PARK;
    }
}
