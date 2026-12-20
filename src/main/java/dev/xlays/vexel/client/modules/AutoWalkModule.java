package dev.xlays.vexel.client.modules;

import dev.xlays.vexel.client.ClientModule;
import dev.xlays.vexel.module.Category;
import net.minecraft.client.Minecraft;

public final class AutoWalkModule extends ClientModule {
    public AutoWalkModule() {
        super("AutoWalk", "Walks forward automatically.", Category.MOVEMENT);
    }

    @Override
    public void onTick(Minecraft mc) {
        mc.options.keyUp.setDown(true);
    }

    @Override
    protected void onDisable() {
        Minecraft.getInstance().options.keyUp.setDown(false);
    }
}
