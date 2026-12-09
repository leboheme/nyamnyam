package com.aramirezochoa.nyamnyam.screen.game.debug;

import com.aramirezochoa.nyamnyam.screen.game.run.CharacterStats;
import com.aramirezochoa.nyamnyam.screen.game.run.CharacterStats.Stat;
import com.aramirezochoa.nyamnyam.screen.game.run.RunState;

import java.util.Locale;
import java.util.function.Supplier;

/** Displays or edits the character stats used by the current run. */
public final class StatsCommand implements DebugCommand {
    private static final String USAGE = "Usage: stats [damage|range|cadence|power|speed <value>]";

    private final Supplier<RunState> runSupplier;

    public StatsCommand(Supplier<RunState> runSupplier) {
        this.runSupplier = runSupplier;
    }

    @Override public String name() { return "stats"; }
    @Override public String description() { return "Show or set character stats for this run"; }

    @Override
    public String execute(String[] arguments) {
        RunState run = runSupplier.get();
        if (run == null) return "stats requires an active run";
        CharacterStats stats = run.getCharacterStats();
        if (arguments.length == 2) {
            Stat stat;
            try {
                stat = Stat.valueOf(arguments[0].toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException ignored) {
                return USAGE;
            }
            try {
                stats.set(stat, Float.parseFloat(arguments[1]));
            } catch (NumberFormatException ignored) {
                return USAGE;
            } catch (IllegalArgumentException error) {
                return error.getMessage();
            }
        } else if (arguments.length != 0) {
            return USAGE;
        }

        return String.format(Locale.ROOT,
                "Damage: %.2f | Range: %.2f | Cadence: %.2f attacks/s | Power: %.2f | Speed: %.2f",
                stats.get(Stat.DAMAGE), stats.get(Stat.RANGE), stats.get(Stat.CADENCE),
                stats.get(Stat.POWER), stats.get(Stat.SPEED));
    }
}
