package com.aramirezochoa.nyamnyam.screen.game.debug;

import java.util.function.IntSupplier;

/** Applies the standard stun API to the vulnerable creatures in the current room. */
public final class StunAllCommand implements DebugCommand {
    private final IntSupplier stunAll;

    public StunAllCommand(IntSupplier stunAll) {
        this.stunAll = stunAll;
    }

    @Override public String name() { return "stunall"; }
    @Override public String description() { return "Stun vulnerable creatures in the current room"; }

    @Override public String execute(String[] arguments) {
        if (arguments.length != 0) return "Usage: stunall";
        int count = stunAll.getAsInt();
        return count < 0 ? "stunall requires an active room" : "Stunned " + count + " creatures";
    }
}
