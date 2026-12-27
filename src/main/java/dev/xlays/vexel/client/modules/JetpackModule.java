package dev.xlays.vexel.client.modules;

import dev.xlays.vexel.client.ClientModule;
import dev.xlays.vexel.module.Category;
import dev.xlays.vexel.module.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;

/** Hold jump in the air to keep rising. */
public final class JetpackModule extends ClientModule {
    private final NumberSetting thrust = add(new NumberSetting("Thrust", 0.3, 0.1, 1.0));

    public JetpackModule() {
        super("Jetpack", "Hold jump to fly upward.", Category.MOVEMENT);
    }

    @Override
    public void onTick(Minecraft mc) {
        LocalPlayer player = mc.player;
        if (player == null || player.getAbilities().flying || !mc.options.keyJump.isDown() || mc.screen != null) {
            return;
        }
        Vec3 v = player.getDeltaMovement();
        player.setDeltaMovement(v.x, Math.max(v.y, thrust.get()), v.z);
    }
}
