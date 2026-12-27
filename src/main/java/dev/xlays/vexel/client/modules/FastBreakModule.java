package dev.xlays.vexel.client.modules;

import dev.xlays.vexel.client.ClientModule;
import dev.xlays.vexel.module.Category;
import net.minecraft.client.Minecraft;

/** Removes the pause between breaking one block and starting the next. Needs the destroyDelay access transformer. */
public final class FastBreakModule extends ClientModule {
    public FastBreakModule() {
        super("FastBreak", "No delay between breaking blocks.", Category.WORLD);
    }

    @Override
    public void onTick(Minecraft mc) {
        if (mc.gameMode != null) {
            mc.gameMode.destroyDelay = 0;
        }
    }
}
