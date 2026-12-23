package dev.xlays.vexel.client.modules;

import dev.xlays.vexel.client.ClientModule;
import dev.xlays.vexel.module.Category;
import net.minecraft.client.Minecraft;

/** Removes the delay between right-clicks. Needs the Minecraft.rightClickDelay access transformer. */
public final class FastUseModule extends ClientModule {
    public FastUseModule() {
        super("FastUse", "No delay between item uses and block placements.", Category.PLAYER);
    }

    @Override
    public void onTick(Minecraft mc) {
        mc.rightClickDelay = 0;
    }
}
