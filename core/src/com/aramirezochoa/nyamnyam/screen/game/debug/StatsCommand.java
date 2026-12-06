package com.aramirezochoa.nyamnyam.screen.game.debug;

import com.aramirezochoa.nyamnyam.Constant;
import com.aramirezochoa.nyamnyam.screen.game.run.RunState;

import java.util.Locale;
import java.util.function.Supplier;

/** Displays attack stats and lets designers tune Wear for the current run. */
public final class StatsCommand implements DebugCommand {
    private final Supplier<RunState> runSupplier;

    public StatsCommand(Supplier<RunState> runSupplier) {
        this.runSupplier = runSupplier;
    }

    @Override public String name() { return "stats"; }
    @Override public String description() { return "Show attack stats or set Wear for this run"; }

    @Override
    public String execute(String[] arguments) {
        RunState run = runSupplier.get();
        if (run == null) return "stats requires an active run";
        if (arguments.length == 2 && arguments[0].equalsIgnoreCase("wear")) {
            int wear;
            try {
                wear = Integer.parseInt(arguments[1]);
            } catch (NumberFormatException ignored) {
                return "Usage: stats wear <positive integer>";
            }
            if (wear <= 0) return "Usage: stats wear <positive integer>";
            run.setWear(wear);
        } else if (arguments.length != 0) {
            return "Usage: stats [wear <positive integer>]";
        }

        float interval = Constant.MAIN_AVATAR_FIRE_TIME_LAPSE;
        return String.format(Locale.ROOT,
                "Wear: %d | Cadence: %.2f attacks/s base (%.2fs interval)", run.getWear(), 1f / interval, interval);
    }
}
