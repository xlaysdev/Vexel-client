package dev.xlays.vexel.client.modules;

import dev.xlays.vexel.client.ClientModule;
import dev.xlays.vexel.module.Category;
import net.minecraft.client.Minecraft;

/** Holds the sneak key for you. */
public final class SneakModule extends ClientModule {
    public SneakModule() {
        super("Sneak", "Always sneak.", Category.PLAYER);
    }

    @Override
    public void onTick(Minecraft mc) {
        mc.options.keyShift.setDown(true);
    }

    @Override
    protected void onDisable() {
        Minecraft.getInstance().options.keyShift.setDown(false);
    }
}
