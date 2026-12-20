package dev.xlays.vexel.client.modules;

import dev.xlays.vexel.client.ClientModule;
import dev.xlays.vexel.module.Category;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.BlockHitResult;

/** Holds the attack button while your crosshair is on a block. */
public final class AutoMineModule extends ClientModule {
    public AutoMineModule() {
        super("AutoMine", "Keeps mining the block you are looking at.", Category.WORLD);
    }

    @Override
    public void onTick(Minecraft mc) {
        boolean onBlock = mc.screen == null && mc.hitResult instanceof BlockHitResult;
        mc.options.keyAttack.setDown(onBlock);
    }

    @Override
    protected void onDisable() {
        Minecraft.getInstance().options.keyAttack.setDown(false);
    }
}
