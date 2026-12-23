package dev.xlays.vexel.client.modules;

import dev.xlays.vexel.client.ClientModule;
import dev.xlays.vexel.module.Category;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;

/** Keeps you afloat in water and lava by pushing you up to the surface. Sneak to dive. */
public final class JesusModule extends ClientModule {
    public JesusModule() {
        super("Jesus", "Float on liquids.", Category.MOVEMENT);
    }

    @Override
    public void onTick(Minecraft mc) {
        LocalPlayer player = mc.player;
        if (player == null || player.getAbilities().flying || player.isShiftKeyDown()) {
            return;
        }
        if (player.isInWater() || player.isInLava()) {
            Vec3 v = player.getDeltaMovement();
            player.setDeltaMovement(v.x, Math.max(v.y, 0.11), v.z);
        }
    }
}
