package dev.xlays.vexel.client.modules;

import dev.xlays.vexel.client.ClientModule;
import dev.xlays.vexel.module.Category;
import dev.xlays.vexel.module.MoveMath;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;

/** In the air, turns your existing speed toward the direction you are pressing. */
public final class StrafeModule extends ClientModule {
    public StrafeModule() {
        super("Strafe", "Full directional control while airborne.", Category.MOVEMENT);
    }

    @Override
    public void onTick(Minecraft mc) {
        LocalPlayer player = mc.player;
        if (player == null || player.onGround() || player.getAbilities().flying || player.isFallFlying()
                || player.isInWater() || player.isInLava() || player.onClimbable()) {
            return;
        }
        double[] dir = MoveMath.direction(player.zza, player.xxa, player.getYRot());
        if (dir[0] == 0 && dir[1] == 0) {
            return;
        }
        Vec3 v = player.getDeltaMovement();
        double speed = Math.hypot(v.x, v.z);
        if (speed < 0.05) {
            return;
        }
        player.setDeltaMovement(dir[0] * speed, v.y, dir[1] * speed);
    }
}
