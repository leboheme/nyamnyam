package com.aramirezochoa.nyamnyam.screen.game.debug;

import com.aramirezochoa.nyamnyam.i18n.LanguageManager;
import com.aramirezochoa.nyamnyam.screen.game.run.RunState;

import java.util.function.Supplier;

/** Sets the soda inventory for the active run. */
public final class SodaCommand implements DebugCommand {
    private final Supplier<RunState> runSupplier;

    public SodaCommand(Supplier<RunState> runSupplier) { this.runSupplier = runSupplier; }

    @Override public String name() { return "soda"; }
    @Override public String description() { return LanguageManager.INSTANCE.getString("debug.soda.description"); }

    @Override public String execute(String[] arguments) {
        LanguageManager language = LanguageManager.INSTANCE;
        RunState run = runSupplier.get();
        if (run == null) return language.getString("debug.soda.noRun");
        if (arguments.length == 1) {
            try {
                run.setSodaCount(Integer.parseInt(arguments[0]));
            } catch (IllegalArgumentException ignored) {
                return language.getString("debug.soda.usage");
            }
        } else if (arguments.length != 0) {
            return language.getString("debug.soda.usage");
        }
        return language.getString("debug.soda.result", Integer.toString(run.getSodaCount()));
    }
}
