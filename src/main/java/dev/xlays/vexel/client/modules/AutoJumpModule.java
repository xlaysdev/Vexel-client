package dev.xlays.vexel.client.modules;

import dev.xlays.vexel.client.ClientModule;
import dev.xlays.vexel.module.Category;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

/** Holds jump while you walk into a block. Releases it again once you are clear. */
public final class AutoJumpModule extends ClientModule {
    private boolean holding;

    public AutoJumpModule() {
        super("AutoJump", "Jumps over obstacles you walk into.", Category.MOVEMENT);
    }

    @Override
    public void onTick(Minecraft mc) {
        LocalPlayer player = mc.player;
        if (player == null) {
            return;
        }
        boolean walking = player.zza != 0 || player.xxa != 0;
        boolean shouldJump = walking && player.onGround() && player.horizontalCollision && !player.isShiftKeyDown();
        if (shouldJump) {
            mc.options.keyJump.setDown(true);
            holding = true;
        } else if (holding) {
            mc.options.keyJump.setDown(false);
            holding = false;
        }
    }

    @Override
    protected void onDisable() {
        if (holding) {
            Minecraft.getInstance().options.keyJump.setDown(false);
            holding = false;
        }
    }
}
