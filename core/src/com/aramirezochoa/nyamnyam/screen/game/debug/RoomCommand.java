package com.aramirezochoa.nyamnyam.screen.game.debug;

import com.aramirezochoa.nyamnyam.i18n.LanguageManager;

import java.util.function.BiFunction;

/** Loads an authored room directly from the compiled world catalogs. */
public final class RoomCommand implements DebugCommand {
    private final BiFunction<String, String, String> loader;

    public RoomCommand(BiFunction<String, String, String> loader) { this.loader = loader; }

    @Override public String name() { return "room"; }
    @Override public String description() { return LanguageManager.INSTANCE.getString("debugRoomDescription"); }

    @Override
    public String execute(String[] arguments) {
        LanguageManager language = LanguageManager.INSTANCE;
        if (arguments.length < 1 || arguments.length > 2) return language.getString("debugRoomUsage");
        try {
            return language.getString("debugRoomLoaded", loader.apply(arguments[0], arguments.length == 2 ? arguments[1] : null));
        } catch (RuntimeException exception) {
            return language.getString("debugRoomFailed", exception.getMessage());
        }
    }
}
