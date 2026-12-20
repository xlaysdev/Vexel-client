package dev.xlays.vexel.client.modules;

import dev.xlays.vexel.client.ClientModule;
import dev.xlays.vexel.module.Category;
import dev.xlays.vexel.module.MoveMath;
import dev.xlays.vexel.module.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;

public final class SpeedModule extends ClientModule {
    /** Blocks per tick; vanilla sprinting is roughly 0.28. Uncalibrated, tune in game. */
    private final NumberSetting speed = add(new NumberSetting("Speed", 0.35, 0.1, 1.5));

    public SpeedModule() {
        super("Speed", "Sets horizontal speed while you move on the ground.", Category.MOVEMENT);
    }

    @Override
    public void onTick(Minecraft mc) {
        LocalPlayer player = mc.player;
        if (player == null || player.getAbilities().flying || player.isInWater() || player.isInLava()
                || !player.onGround()) {
            return;
        }
        double[] dir = MoveMath.direction(player.zza, player.xxa, player.getYRot());
        if (dir[0] == 0 && dir[1] == 0) {
            return;
        }
        Vec3 current = player.getDeltaMovement();
        player.setDeltaMovement(dir[0] * speed.get(), current.y, dir[1] * speed.get());
    }
}
