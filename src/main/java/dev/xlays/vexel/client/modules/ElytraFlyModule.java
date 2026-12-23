package dev.xlays.vexel.client.modules;

import dev.xlays.vexel.client.ClientModule;
import dev.xlays.vexel.module.BoolSetting;
import dev.xlays.vexel.module.Category;
import dev.xlays.vexel.module.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;

/**
 * While gliding: forward flies along your view, jump rises, sneak descends, and with Hover on
 * you stay level when no key is pressed. Speed is blocks per tick and uncalibrated.
 */
public final class ElytraFlyModule extends ClientModule {
    private final NumberSetting speed = add(new NumberSetting("Speed", 1.0, 0.3, 3.0));
    private final BoolSetting hover = add(new BoolSetting("Hover", true));

    public ElytraFlyModule() {
        super("ElytraFly", "Controlled elytra flight.", Category.MOVEMENT);
    }

    @Override
    public void onTick(Minecraft mc) {
        LocalPlayer player = mc.player;
        if (player == null || !player.isFallFlying()) {
            return;
        }
        double s = speed.get();
        Vec3 v = player.getDeltaMovement();
        if (mc.options.keyUp.isDown()) {
            Vec3 look = player.getLookAngle();
            player.setDeltaMovement(look.x * s, look.y * s, look.z * s);
        } else if (mc.options.keyJump.isDown()) {
            player.setDeltaMovement(v.x * 0.95, s * 0.5, v.z * 0.95);
        } else if (mc.options.keyShift.isDown()) {
            player.setDeltaMovement(v.x * 0.95, -s * 0.5, v.z * 0.95);
        } else if (hover.get()) {
            player.setDeltaMovement(v.x * 0.9, 0.0, v.z * 0.9);
        }
    }
}
