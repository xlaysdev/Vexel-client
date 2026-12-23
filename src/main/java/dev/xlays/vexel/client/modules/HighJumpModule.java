package dev.xlays.vexel.client.modules;

import dev.xlays.vexel.client.ClientModule;
import dev.xlays.vexel.module.Category;
import dev.xlays.vexel.module.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;

public final class HighJumpModule extends ClientModule {
    /** Upward speed in blocks per tick. Vanilla is 0.42, which is a one-block jump. */
    private final NumberSetting power = add(new NumberSetting("Jump Power", 0.8, 0.43, 2.0));

    public HighJumpModule() {
        super("HighJump", "Jump much higher.", Category.MOVEMENT);
    }

    @Override
    public void onTick(Minecraft mc) {
        LocalPlayer player = mc.player;
        if (player == null || player.getAbilities().flying || player.isInWater() || player.isInLava()) {
            return;
        }
        Vec3 v = player.getDeltaMovement();
        // Just after takeoff vanilla leaves vertical speed near 0.42: replace it once per jump.
        if (!player.onGround() && v.y > 0.3 && v.y <= 0.42 + 1.0e-3 && player.fallDistance == 0.0) {
            player.setDeltaMovement(v.x, power.get(), v.z);
        }
    }
}
