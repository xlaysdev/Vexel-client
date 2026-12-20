package dev.xlays.vexel.client.modules;

import dev.xlays.vexel.client.ClientModule;
import dev.xlays.vexel.module.Category;
import dev.xlays.vexel.module.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Pulls you down quickly when you walk off a ledge that has ground within reach. */
public final class ReverseStepModule extends ClientModule {
    private final NumberSetting height = add(new NumberSetting("Height", 2.0, 1.0, 4.0));
    private boolean wasOnGround;

    public ReverseStepModule() {
        super("ReverseStep", "Quickly descends short drops.", Category.MOVEMENT);
    }

    @Override
    public void onTick(Minecraft mc) {
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null) {
            return;
        }
        boolean onGround = player.onGround();
        Vec3 v = player.getDeltaMovement();
        boolean steppedOff = wasOnGround && !onGround && v.y <= 0;
        wasOnGround = onGround;
        if (!steppedOff || player.getAbilities().flying || player.isInWater() || player.isInLava()
                || player.onClimbable()) {
            return;
        }
        AABB below = player.getBoundingBox().expandTowards(0, -height.get(), 0);
        if (!mc.level.noCollision(player, below)) {
            player.setDeltaMovement(v.x, -1.0, v.z);
        }
    }

    @Override
    protected void onDisable() {
        wasOnGround = false;
    }
}
