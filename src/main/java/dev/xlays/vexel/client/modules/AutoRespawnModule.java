package dev.xlays.vexel.client.modules;

import dev.xlays.vexel.client.ClientModule;
import dev.xlays.vexel.module.Category;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

public final class AutoRespawnModule extends ClientModule {
    public AutoRespawnModule() {
        super("AutoRespawn", "Respawns immediately after dying.", Category.PLAYER);
    }

    @Override
    public void onTick(Minecraft mc) {
        LocalPlayer player = mc.player;
        if (player != null && player.isDeadOrDying()) {
            player.respawn();
        }
    }
}
