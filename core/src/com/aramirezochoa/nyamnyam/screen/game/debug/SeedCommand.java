package com.aramirezochoa.nyamnyam.screen.game.debug;

import com.aramirezochoa.nyamnyam.screen.game.run.AreaDefinition;

import java.util.function.LongConsumer;
import java.util.function.Supplier;

/** Starts a seeded one-cell composition area from its authored catalog. */
public final class SeedCommand implements DebugCommand {
    private final LongConsumer loader;
    private final Supplier<String> status;

    public SeedCommand(LongConsumer loader, Supplier<String> status) {
        this.loader = loader;
        this.status = status;
    }

    @Override public String name() { return "seed"; }

    @Override public String description() { return "Show current generated route or load one by seed"; }

    @Override
    public String execute(String[] arguments) {
        if (arguments.length == 0) return status.get();
        if (arguments.length > 1) return "Usage: seed [number]";
        try {
            long seed = Long.parseLong(arguments[0]);
            loader.accept(seed);
            return "Started " + AreaDefinition.THE_LOBBY.id() + " with seed " + seed;
        } catch (NumberFormatException exception) {
            return "Invalid seed: " + arguments[0];
        } catch (RuntimeException exception) {
            return "Run generation failed: " + exception.getMessage();
        }
    }
}
