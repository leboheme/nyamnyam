package com.aramirezochoa.nyamnyam.screen.game.run;

public enum DropFoodType {
    VERDURE_LETTUCE,
    VERDURE_CABBAGE,
    VERDURE_CARROT,
    VERDURE_BROCCOLI,
    FRUIT_APPLE,
    FRUIT_BANANA,
    FRUIT_CHERRIES,
    FRUIT_ORANGE,
    FRUIT_PINEAPPLE;

    public boolean isVerdure() {
        return name().startsWith("VERDURE_");
    }

    public boolean isFruit() {
        return name().startsWith("FRUIT_");
    }
}
