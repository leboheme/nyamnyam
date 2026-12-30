package com.aramirezochoa.nyamnyam.screen.game.debug;

import com.aramirezochoa.nyamnyam.i18n.LanguageManager;
import com.aramirezochoa.nyamnyam.screen.game.run.CharacterStats;
import com.aramirezochoa.nyamnyam.screen.game.run.CharacterStats.Stat;
import com.aramirezochoa.nyamnyam.screen.game.run.RunState;

import java.util.Locale;
import java.util.function.Supplier;

/** Displays or edits the character stats used by the current run. */
public final class StatsCommand implements DebugCommand {
    private final Supplier<RunState> runSupplier;

    public StatsCommand(Supplier<RunState> runSupplier) {
        this.runSupplier = runSupplier;
    }

    @Override public String name() { return "stats"; }
    @Override public String description() { return LanguageManager.INSTANCE.getString("debugStatsDescription"); }

    @Override
    public String execute(String[] arguments) {
        RunState run = runSupplier.get();
        LanguageManager language = LanguageManager.INSTANCE;
        if (run == null) return language.getString("debugStatsRequiresRun");
        CharacterStats stats = run.getCharacterStats();
        if (arguments.length == 2) {
            Stat stat;
            try {
                stat = Stat.valueOf(arguments[0].toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException ignored) {
                return language.getString("debugStatsUsage");
            }
            try {
                stats.set(stat, Float.parseFloat(arguments[1]));
            } catch (NumberFormatException ignored) {
                return language.getString("debugStatsUsage");
            } catch (IllegalArgumentException error) {
                return error.getMessage();
            }
        } else if (arguments.length != 0) {
            return language.getString("debugStatsUsage");
        }

        return language.getString("debugStatsStatus",
                format(stats.get(Stat.DAMAGE)), format(stats.get(Stat.RANGE)),
                format(stats.get(Stat.CADENCE)), format(stats.get(Stat.POWER)),
                format(stats.get(Stat.SPEED)), format(stats.get(Stat.LUCK)), format(stats.get(Stat.SIZE)));
    }

    private static String format(float value) { return String.format(Locale.ROOT, "%.2f", value); }
}
