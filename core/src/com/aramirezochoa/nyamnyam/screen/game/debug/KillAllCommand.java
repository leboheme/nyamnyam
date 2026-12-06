package com.aramirezochoa.nyamnyam.screen.game.debug;

import java.util.function.IntSupplier;

/** Debug shortcut through the normal defeat and bubble burst paths. */
public final class KillAllCommand implements DebugCommand {
    private final IntSupplier defeatAll;

    public KillAllCommand(IntSupplier defeatAll) {
        this.defeatAll = defeatAll;
    }

    @Override public String name() { return "killall"; }
    @Override public String description() { return "Defeat active creatures and burst bubbles in the current room"; }

    @Override public String execute(String[] arguments) {
        if (arguments.length != 0) return "Usage: killall";
        int count = defeatAll.getAsInt();
        return count < 0 ? "killall requires an active room"
                : "Defeat requested for " + count + " active creatures. Burst requested for all bubbles.";
    }
}
