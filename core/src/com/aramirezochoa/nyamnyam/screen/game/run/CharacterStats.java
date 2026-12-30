package com.aramirezochoa.nyamnyam.screen.game.run;

import java.util.EnumMap;

/** Mutable character stats shared by the player across rooms in a run. */
public final class CharacterStats {
    public enum Stat { DAMAGE, RANGE, CADENCE, POWER, SPEED, LUCK, SIZE }

    private final EnumMap<Stat, Float> values = new EnumMap<>(Stat.class);

    public static CharacterStats nyam() {
        CharacterStats stats = new CharacterStats();
        stats.set(Stat.DAMAGE, 3f);
        stats.set(Stat.RANGE, 2.2f);
        stats.set(Stat.CADENCE, 1.2f);
        stats.set(Stat.POWER, 1f);
        stats.set(Stat.SPEED, 0.8f);
        stats.set(Stat.LUCK, 1f);
        stats.set(Stat.SIZE, 1f);
        return stats;
    }

    private CharacterStats() { }

    public float get(Stat stat) { return values.get(stat); }

    public void set(Stat stat, float value) {
        if (!Float.isFinite(value)) throw new IllegalArgumentException("Stat must be finite");
        float effective = switch (stat) {
            case DAMAGE -> Math.max(0.5f, value);
            case RANGE -> Math.max(0f, value);
            case POWER -> Math.max(0.25f, value);
            case SPEED -> Math.max(0f, Math.min(2.7f, value));
            case LUCK -> Math.max(0f, Math.min(2f, value));
            case SIZE -> Math.max(0.4f, Math.min(3f, value));
            case CADENCE -> {
                if (value <= 0f || !Float.isFinite(1f / value)) {
                    throw new IllegalArgumentException("Cadence must be positive with a finite interval");
                }
                yield value;
            }
        };
        values.put(stat, effective);
    }
}
