package dev.xlays.vexel.client.modules;

import dev.xlays.vexel.client.ClientModule;
import dev.xlays.vexel.module.Category;
import dev.xlays.vexel.module.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;

public final class SpiderModule extends ClientModule {
    private final NumberSetting speed = add(new NumberSetting("Speed", 0.2, 0.1, 0.6));

    public SpiderModule() {
        super("Spider", "Climb walls you are pressed against.", Category.MOVEMENT);
    }

    @Override
    public void onTick(Minecraft mc) {
        LocalPlayer player = mc.player;
        if (player == null || player.getAbilities().flying || !player.horizontalCollision) {
            return;
        }
        Vec3 v = player.getDeltaMovement();
        player.setDeltaMovement(v.x, Math.max(v.y, speed.get()), v.z);
    }
}
