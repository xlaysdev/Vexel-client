package dev.xlays.vexel.client.modules;

import dev.xlays.vexel.client.ClientModule;
import dev.xlays.vexel.module.Category;
import dev.xlays.vexel.module.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;

/** Tells the server you are on the ground while falling, so the landing deals no fall damage. */
public final class NoFallModule extends ClientModule {
    private final NumberSetting distance = add(new NumberSetting("Fall Distance", 2.5, 1.0, 10.0));

    public NoFallModule() {
        super("NoFall", "Prevents fall damage.", Category.MOVEMENT);
    }

    @Override
    public void onTick(Minecraft mc) {
        LocalPlayer player = mc.player;
        if (player == null || mc.getConnection() == null || player.getAbilities().flying || player.isFallFlying()
                || player.fallDistance <= distance.get()) {
            return;
        }
        mc.getConnection().send(new ServerboundMovePlayerPacket.StatusOnly(true, player.horizontalCollision));
    }
}
