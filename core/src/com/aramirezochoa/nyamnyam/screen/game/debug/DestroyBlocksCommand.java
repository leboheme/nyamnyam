package com.aramirezochoa.nyamnyam.screen.game.debug;

import com.aramirezochoa.nyamnyam.i18n.LanguageManager;
import java.util.function.IntSupplier;

/** Destroys the current room's breakable props through their normal reaction. */
public final class DestroyBlocksCommand implements DebugCommand {
    private final IntSupplier destroyBlocks;

    public DestroyBlocksCommand(IntSupplier destroyBlocks) { this.destroyBlocks = destroyBlocks; }

    @Override public String name() { return "destroyblocks"; }
    @Override public String description() { return LanguageManager.INSTANCE.getString("debug.destroyblocks.description"); }

    @Override public String execute(String[] arguments) {
        if (arguments.length != 0) return LanguageManager.INSTANCE.getString("debug.destroyblocks.usage");
        int count = destroyBlocks.getAsInt();
        return count < 0 ? LanguageManager.INSTANCE.getString("debug.destroyblocks.noRoom")
                : LanguageManager.INSTANCE.getString("debug.destroyblocks.result", Integer.toString(count));
    }
}
