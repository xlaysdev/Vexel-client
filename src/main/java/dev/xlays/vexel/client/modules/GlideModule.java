package dev.xlays.vexel.client.modules;

import dev.xlays.vexel.client.ClientModule;
import dev.xlays.vexel.module.Category;
import dev.xlays.vexel.module.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;

/** Caps your falling speed. */
public final class GlideModule extends ClientModule {
    private final NumberSetting fallSpeed = add(new NumberSetting("Fall Speed", 0.08, 0.02, 0.3));

    public GlideModule() {
        super("Glide", "Slows your fall.", Category.MOVEMENT);
    }

    @Override
    public void onTick(Minecraft mc) {
        LocalPlayer player = mc.player;
        if (player == null || player.onGround() || player.getAbilities().flying || player.isFallFlying()
                || player.isInWater() || player.isInLava() || player.onClimbable()) {
            return;
        }
        Vec3 v = player.getDeltaMovement();
        if (v.y < -fallSpeed.get()) {
            player.setDeltaMovement(v.x, -fallSpeed.get(), v.z);
        }
    }
}
