package dev.xlays.vexel.client.modules;

import dev.xlays.vexel.client.ClientModule;
import dev.xlays.vexel.module.Category;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Stops you at ledges unless you are jumping. Look-ahead is two ticks of your current speed. */
public final class SafeWalkModule extends ClientModule {
    public SafeWalkModule() {
        super("SafeWalk", "Does not let you walk off edges.", Category.MOVEMENT);
    }

    @Override
    public void onTick(Minecraft mc) {
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null || !player.onGround() || player.getAbilities().flying
                || mc.options.keyJump.isDown()) {
            return;
        }
        Vec3 v = player.getDeltaMovement();
        if (v.x * v.x + v.z * v.z < 1.0e-6) {
            return;
        }
        AABB ahead = player.getBoundingBox().move(v.x * 2.0, -0.6, v.z * 2.0);
        if (mc.level.noCollision(player, ahead)) {
            player.setDeltaMovement(0.0, v.y, 0.0);
        }
    }
}
