package dev.xlays.vexel.client.modules;

import dev.xlays.vexel.client.ClientModule;
import dev.xlays.vexel.module.Category;
import dev.xlays.vexel.module.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;

public final class FastClimbModule extends ClientModule {
    /** Blocks per tick upward; vanilla ladder climbing is 0.2. Uncalibrated. */
    private final NumberSetting speed = add(new NumberSetting("Speed", 0.3, 0.2, 1.0));

    public FastClimbModule() {
        super("FastClimb", "Climbs ladders and vines faster.", Category.MOVEMENT);
    }

    @Override
    public void onTick(Minecraft mc) {
        LocalPlayer player = mc.player;
        if (player == null || !player.onClimbable()) {
            return;
        }
        if (player.horizontalCollision || mc.options.keyJump.isDown()) {
            Vec3 v = player.getDeltaMovement();
            player.setDeltaMovement(v.x, speed.get(), v.z);
        }
    }
}
