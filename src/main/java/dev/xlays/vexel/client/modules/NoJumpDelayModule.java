package dev.xlays.vexel.client.modules;

import dev.xlays.vexel.client.ClientModule;
import dev.xlays.vexel.module.Category;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

/** Needs the LivingEntity.noJumpDelay access transformer in META-INF/accesstransformer.cfg. */
public final class NoJumpDelayModule extends ClientModule {
    public NoJumpDelayModule() {
        super("NoJumpDelay", "Removes the delay between jumps.", Category.MOVEMENT);
    }

    @Override
    public void onTick(Minecraft mc) {
        LocalPlayer player = mc.player;
        if (player != null) {
            player.noJumpDelay = 0;
        }
    }
}
