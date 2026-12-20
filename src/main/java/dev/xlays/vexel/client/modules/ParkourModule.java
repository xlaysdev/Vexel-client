package dev.xlays.vexel.client.modules;

import dev.xlays.vexel.client.ClientModule;
import dev.xlays.vexel.module.Category;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Jumps when the next step would take you off the edge of a block. */
public final class ParkourModule extends ClientModule {
    private static final double JUMP_VELOCITY = 0.42;

    public ParkourModule() {
        super("Parkour", "Jumps automatically at block edges.", Category.MOVEMENT);
    }

    @Override
    public void onTick(Minecraft mc) {
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null || !player.onGround() || player.isShiftKeyDown()
                || player.getAbilities().flying) {
            return;
        }
        Vec3 v = player.getDeltaMovement();
        if (v.x * v.x + v.z * v.z < 1.0e-4) {
            return;
        }
        AABB nextStepBelow = player.getBoundingBox().move(v.x, -0.5, v.z);
        if (mc.level.noCollision(player, nextStepBelow)) {
            player.setDeltaMovement(v.x, JUMP_VELOCITY, v.z);
        }
    }
}
